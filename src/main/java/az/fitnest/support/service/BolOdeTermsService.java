package az.fitnest.support.service;

import az.fitnest.support.dto.BolOdeTermsContent;
import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.exception.ResourceNotFoundException;
import az.fitnest.support.model.entity.BolOdeTerms;
import az.fitnest.support.repository.BolOdeTermsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/** The database is the source of truth; the classpath JSON only fills an empty table. */
@Slf4j
@Service
@RequiredArgsConstructor
public class BolOdeTermsService {

    static final String DEFAULT_LANGUAGE = "az";
    static final String SEED_RESOURCE = "content/bol-ode-terms-az.json";
    private static final Set<String> LANGUAGES = Set.of(DEFAULT_LANGUAGE, "en", "ru");

    private final BolOdeTermsRepository repository;
    private final JsonMapper jsonMapper;

    public record Published(String etag, BolOdeTermsContent content) {
    }

    /** Unknown or not yet translated languages fall back to Azerbaijani. */
    public Published get(String lang) {
        String language = normalize(lang);
        String json = repository.findByLanguage(LANGUAGES.contains(language) ? language : DEFAULT_LANGUAGE)
                .or(() -> repository.findByLanguage(DEFAULT_LANGUAGE))
                .map(BolOdeTerms::getContent)
                .orElseThrow(() -> new ResourceNotFoundException("Böl ödə şərtləri tapılmadı"));
        return new Published(
                DigestUtils.md5DigestAsHex(json.getBytes(StandardCharsets.UTF_8)),
                jsonMapper.readValue(json, BolOdeTermsContent.class));
    }

    public BolOdeTermsContent save(String lang, BolOdeTermsContent content, Long adminId) {
        String language = normalize(lang);
        if (!LANGUAGES.contains(language)) {
            throw new BadRequestException("lang az, en və ya ru olmalıdır");
        }
        BolOdeTerms terms = repository.findByLanguage(language).orElseGet(() -> new BolOdeTerms(language));
        terms.setContent(jsonMapper.writeValueAsString(content));
        terms.setLastModifiedBy(String.valueOf(adminId));
        repository.save(terms);
        return content;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedDefault() {
        // A content problem must never stop the service from starting.
        try {
            if (repository.findByLanguage(DEFAULT_LANGUAGE).isEmpty()) {
                BolOdeTerms terms = new BolOdeTerms(DEFAULT_LANGUAGE);
                terms.setContent(new ClassPathResource(SEED_RESOURCE).getContentAsString(StandardCharsets.UTF_8));
                repository.save(terms);
            }
        } catch (IOException | DataAccessException e) {
            // Includes the unique violation when another replica seeds first.
            log.warn("Böl ödə terms were not seeded", e);
        }
    }

    private static String normalize(String lang) {
        return lang == null ? DEFAULT_LANGUAGE : lang.trim().toLowerCase(Locale.ROOT);
    }
}

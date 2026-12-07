package az.fitnest.support.service;

import az.fitnest.support.client.UserServiceGrpcClient;
import az.fitnest.support.dto.BolOdeTermsContent;
import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.exception.ResourceNotFoundException;
import az.fitnest.support.model.entity.BolOdeTerms;
import az.fitnest.support.repository.BolOdeTermsRepository;
import io.grpc.StatusRuntimeException;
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
    private final UserServiceGrpcClient userClient;

    public record Published(String etag, BolOdeTermsContent content) {
    }

    /** A language that is not yet translated falls back to Azerbaijani. */
    public Published get(String acceptLanguage, Long userId) {
        String json = repository.findByLanguage(resolveLanguage(acceptLanguage, userId))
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

    // Same order as the gym endpoints: request header, then the user's saved language, then AZ.
    private String resolveLanguage(String acceptLanguage, Long userId) {
        if (acceptLanguage != null) {
            String requested = normalize(acceptLanguage.split("[,;-]", 2)[0]);
            if (LANGUAGES.contains(requested)) {
                return requested;
            }
        }
        try {
            String saved = normalize(userClient.getUserLanguage(userId));
            return LANGUAGES.contains(saved) ? saved : DEFAULT_LANGUAGE;
        } catch (StatusRuntimeException e) {
            log.warn("User language lookup failed for user {}: {}", userId, e.getStatus().getCode());
            return DEFAULT_LANGUAGE;
        }
    }

    private static String normalize(String lang) {
        return lang == null ? DEFAULT_LANGUAGE : lang.trim().toLowerCase(Locale.ROOT);
    }
}

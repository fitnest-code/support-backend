package az.fitnest.support.service;

import az.fitnest.support.client.UserServiceGrpcClient;
import az.fitnest.support.dto.TermsContent;
import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.landing.LandingCache;
import az.fitnest.support.model.entity.ContentTerms;
import az.fitnest.support.model.enums.TermsPage;
import az.fitnest.support.repository.ContentTermsRepository;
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
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The database is the source of truth; the classpath JSON is shown until an admin saves a text. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentTermsService {

    private static final String DEFAULT_LANGUAGE = "az";
    private static final Set<String> LANGUAGES = Set.of(DEFAULT_LANGUAGE, "en", "ru");

    private final ContentTermsRepository repository;
    private final JsonMapper jsonMapper;
    private final UserServiceGrpcClient userClient;
    private final LandingCache cache;

    public record Published(String etag, TermsContent content) {
    }

    /** A language that is not yet translated falls back to Azerbaijani. */
    public Published get(TermsPage page, String acceptLanguage, Long userId) {
        Map<String, Published> texts = cache.get(page.getPath(), () -> load(page));
        Published azerbaijani = texts.get(DEFAULT_LANGUAGE);
        // Nothing to choose from: do not ask user-backend for the user's language.
        return texts.size() == 1
                ? azerbaijani
                : texts.getOrDefault(resolveLanguage(acceptLanguage, userId), azerbaijani);
    }

    public TermsContent save(TermsPage page, String lang, TermsContent content, Long adminId) {
        String language = normalize(lang);
        if (!LANGUAGES.contains(language)) {
            throw new BadRequestException("lang az, en və ya ru olmalıdır");
        }
        ContentTerms terms = repository.findByPageAndLanguage(page.getPath(), language)
                .orElseGet(() -> new ContentTerms(page.getPath(), language));
        terms.setContent(jsonMapper.writeValueAsString(content));
        terms.setLastModifiedBy(String.valueOf(adminId));
        repository.save(terms);
        return content;
    }

    /** Böl ödə texts used to have their own table. Remove once this has run on production. */
    @EventListener(ApplicationReadyEvent.class)
    public void copyOldBolOdeTerms() {
        // A content problem must never stop the service from starting; the next start tries again.
        try {
            if (repository.hasOldBolOdeTable() && repository.copyOldBolOdeTerms() > 0) {
                cache.clear();
            }
        } catch (DataAccessException e) {
            log.warn("Old Böl ödə terms were not copied", e);
        }
    }

    private Map<String, Published> load(TermsPage page) {
        Map<String, Published> texts = new HashMap<>();
        repository.findByPage(page.getPath()).forEach(row -> texts.put(row.getLanguage(), publish(row.getContent())));
        texts.computeIfAbsent(DEFAULT_LANGUAGE, ignored -> publish(builtIn(page)));
        return Map.copyOf(texts);
    }

    private Published publish(String json) {
        return new Published(
                DigestUtils.md5DigestAsHex(json.getBytes(StandardCharsets.UTF_8)),
                jsonMapper.readValue(json, TermsContent.class));
    }

    private static String builtIn(TermsPage page) {
        try {
            return new ClassPathResource("content/" + page.getPath() + "-az.json").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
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

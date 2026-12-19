package az.fitnest.support.landing;

import az.fitnest.support.landing.LandingContent.Category;
import az.fitnest.support.landing.LandingContent.Contact;
import az.fitnest.support.landing.LandingContent.Faq;
import az.fitnest.support.landing.LandingContent.Faqs;
import az.fitnest.support.model.entity.FAQCategory;
import az.fitnest.support.model.entity.Translation;
import az.fitnest.support.repository.ContactDetailsRepository;
import az.fitnest.support.repository.FAQCategoryRepository;
import az.fitnest.support.repository.SupportFAQRepository;
import az.fitnest.support.repository.TranslationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
class LandingContentService {

    private static final Pattern EMAIL = Pattern.compile("[^\\s@<>]{1,64}@[^\\s@<>]{1,55}");
    private static final Pattern PHONE = Pattern.compile("[+0-9() \\-]{5,32}");

    private final LandingCache cache;
    private final SupportFAQRepository faqs;
    private final FAQCategoryRepository categories;
    private final ContactDetailsRepository contacts;
    private final TranslationRepository translations;

    Faqs faqs(LandingLanguage language) {
        return cache.get("faqs-" + language, () -> loadFaqs(language));
    }

    /** Only pictures of categories: without the check any stored file could be read by guessing its number. */
    boolean isPublicImage(String fileId) {
        String url = FAQCategory.IMAGE_PATH + fileId;
        return faqs(LandingLanguage.AZ).categories().stream().anyMatch(category -> url.equals(category.imageUrl()));
    }

    Contact contact() {
        return cache.get("contact", () -> contacts.findSingleton()
                .map(row -> new Contact(only(EMAIL, row.getEmail()), only(PHONE, row.getMobileNumber())))
                .orElseGet(() -> new Contact(null, null)));
    }

    private Faqs loadFaqs(LandingLanguage language) {
        Map<String, String> translated = new HashMap<>();
        if (language != LandingLanguage.AZ) {
            for (Translation row : translations.findByEntityTypeInAndLanguageCode(
                    List.of("SUPPORT_FAQ", "FAQ_CATEGORY"), language.name())) {
                translated.put(key(row.getEntityType(), row.getEntityId(), row.getFieldName()), row.getFieldValue());
            }
        }
        List<Faq> items = faqs.findAllFetched().stream().map(faq -> new Faq(
                faq.getId(),
                text(translated, "SUPPORT_FAQ", faq.getId(), "question", faq.getQuestion()),
                text(translated, "SUPPORT_FAQ", faq.getId(), "answer", faq.getAnswer()),
                faq.getCategory() == null ? null : category(faq.getCategory(), translated))).toList();
        return new Faqs(items, categories.findAll(Sort.by("id")).stream().map(row -> category(row, translated)).toList());
    }

    private static Category category(FAQCategory row, Map<String, String> translated) {
        return new Category(row.getId(), text(translated, "FAQ_CATEGORY", row.getId(), "name", row.getName()), row.imageUrl());
    }

    private static String text(Map<String, String> translated, String type, Long id, String field, String azerbaijani) {
        String value = translated.get(key(type, id.toString(), field));
        return value == null || value.isBlank() ? azerbaijani : value;
    }

    private static String key(String type, String id, String field) {
        return type + '|' + id + '|' + field;
    }

    private static String only(Pattern allowed, String value) {
        String trimmed = value == null ? "" : value.trim();
        return allowed.matcher(trimmed).matches() ? trimmed : null;
    }
}

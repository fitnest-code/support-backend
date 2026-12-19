package az.fitnest.support.landing;

import java.util.List;

/** What the website reads from this service. */
public final class LandingContent {

    private LandingContent() {
    }

    public record Contact(String email, String phone) {
    }

    public record Category(Long id, String name, String imageUrl) {
    }

    public record Faq(Long id, String question, String answer, Category category) {
    }

    public record Faqs(List<Faq> items, List<Category> categories) {
    }
}

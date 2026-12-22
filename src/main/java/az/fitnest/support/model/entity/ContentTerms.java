package az.fitnest.support.model.entity;

import az.fitnest.support.landing.LandingChangeListener;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One row per page and language; {@code content} is a TermsContent as JSON. */
@Entity
@Table(name = "content_terms", uniqueConstraints =
        @UniqueConstraint(name = "uk_content_terms_page_language", columnNames = {"page", "language"}))
@EntityListeners(LandingChangeListener.class)
@Getter
@Setter
@NoArgsConstructor
public class ContentTerms extends BaseAuditableEntity {

    /** The last part of the address, see TermsPage. */
    @Column(name = "page", nullable = false, length = 50)
    private String page;

    @Column(name = "language", nullable = false, length = 2)
    private String language;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    public ContentTerms(String page, String language) {
        this.page = page;
        this.language = language;
    }
}

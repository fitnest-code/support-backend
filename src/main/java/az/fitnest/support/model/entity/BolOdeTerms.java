package az.fitnest.support.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One row per language; {@code content} is a BolOdeTermsContent as JSON. */
@Entity
@Table(name = "bol_ode_terms")
@Getter
@Setter
@NoArgsConstructor
public class BolOdeTerms extends BaseAuditableEntity {

    @Column(name = "language", nullable = false, unique = true, length = 2)
    private String language;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    public BolOdeTerms(String language) {
        this.language = language;
    }
}

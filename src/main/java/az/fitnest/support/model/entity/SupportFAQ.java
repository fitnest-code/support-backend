package az.fitnest.support.model.entity;

import az.fitnest.support.landing.LandingChangeListener;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@EntityListeners(LandingChangeListener.class)
@Table(name = "support_faqs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SupportFAQ extends BaseEntity {

    @Column(name = "question", nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(name = "answer", nullable = false, columnDefinition = "TEXT")
    private String answer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private FAQCategory category;
}

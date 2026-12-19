package az.fitnest.support.model.entity;

import az.fitnest.support.landing.LandingChangeListener;
import jakarta.persistence.*;
import lombok.*;

@Entity
@EntityListeners(LandingChangeListener.class)
@Table(name = "faq_categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FAQCategory {
    public static final String IMAGE_PATH = "/landing/v1/faqs/images/";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    /** Number of the picture in the storage service; null without one. */
    @Column(name = "image_file_id", length = 19)
    private String imageFileId;

    public String imageUrl() {
        return imageFileId == null ? null : IMAGE_PATH + imageFileId;
    }
}

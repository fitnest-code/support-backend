package az.fitnest.support.repository;

import az.fitnest.support.model.entity.SupportFAQ;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SupportFAQRepository extends JpaRepository<SupportFAQ, Long> {
    Page<SupportFAQ> findAllByCategory_Id(Long categoryId, Pageable pageable);

    @Query("SELECT f FROM SupportFAQ f JOIN FETCH f.category WHERE (:categoryId IS NULL OR f.category.id = :categoryId)")
    Page<SupportFAQ> findAllWithCategory(@Param("categoryId") Long categoryId, Pageable pageable);

    // Matches the text the admin sees: translation for :lang when non-blank, else the base (AZ) column.
    // Pass lang "-" for AZ (no translation rows). :pattern is a folded, escaped LIKE pattern from SearchText.
    String SEEN_Q = "coalesce(nullif(trim((select t.fieldValue from Translation t where t.entityType = 'SUPPORT_FAQ' "
            + "and t.entityId = cast(f.id as string) and t.languageCode = :lang and t.fieldName = 'question')), ''), f.question)";
    String SEEN_A = "coalesce(nullif(trim((select t.fieldValue from Translation t where t.entityType = 'SUPPORT_FAQ' "
            + "and t.entityId = cast(f.id as string) and t.languageCode = :lang and t.fieldName = 'answer')), ''), f.answer)";
    String SEARCH_WHERE = " WHERE (:categoryId IS NULL OR f.category.id = :categoryId) AND ("
            + "translate(lower(" + SEEN_Q + "), 'ıəöüşçğİ', 'ieouscgi') like :pattern escape '\\' "
            + "OR translate(lower(" + SEEN_A + "), 'ıəöüşçğİ', 'ieouscgi') like :pattern escape '\\')";

    @Query(value = "SELECT f FROM SupportFAQ f JOIN FETCH f.category" + SEARCH_WHERE + " ORDER BY f.id ASC",
            countQuery = "SELECT count(f) FROM SupportFAQ f" + SEARCH_WHERE)
    Page<SupportFAQ> search(@Param("categoryId") Long categoryId, @Param("pattern") String pattern,
            @Param("lang") String lang, Pageable pageable);

    @Query("SELECT f FROM SupportFAQ f LEFT JOIN FETCH f.category ORDER BY f.id ASC")
    List<SupportFAQ> findAllFetched();

    boolean existsByCategoryId(Long categoryId);
}

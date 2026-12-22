package az.fitnest.support.repository;

import az.fitnest.support.model.entity.ContentTerms;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface ContentTermsRepository extends JpaRepository<ContentTerms, Long> {

    List<ContentTerms> findByPage(String page);

    Optional<ContentTerms> findByPageAndLanguage(String page, String language);

    @Query(value = "SELECT to_regclass('bol_ode_terms') IS NOT NULL", nativeQuery = true)
    boolean hasOldBolOdeTable();

    /** Never overwrites: a text saved in the new table is newer than the old one. */
    @Transactional
    @Modifying
    @Query(value = """
            INSERT INTO content_terms (page, language, content, created_date, last_modified_date, created_by, last_modified_by)
            SELECT 'bol-ode-terms', language, content, created_date, last_modified_date, created_by, last_modified_by
            FROM bol_ode_terms
            ON CONFLICT (page, language) DO NOTHING
            """, nativeQuery = true)
    int copyOldBolOdeTerms();
}

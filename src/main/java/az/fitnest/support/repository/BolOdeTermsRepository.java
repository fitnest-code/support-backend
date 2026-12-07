package az.fitnest.support.repository;

import az.fitnest.support.model.entity.BolOdeTerms;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BolOdeTermsRepository extends JpaRepository<BolOdeTerms, Long> {
    Optional<BolOdeTerms> findByLanguage(String language);
}

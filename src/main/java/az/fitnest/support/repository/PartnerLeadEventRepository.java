package az.fitnest.support.repository;

import az.fitnest.support.model.entity.PartnerLeadEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartnerLeadEventRepository extends JpaRepository<PartnerLeadEvent, Long> {
    List<PartnerLeadEvent> findAllByLeadIdOrderByCreatedAtDescIdDesc(Long leadId);
}

package az.fitnest.support.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One change to a partner application, for its history: what changed, from what to what, by which admin. */
@Entity
@Table(name = "partner_lead_events", indexes = @Index(name = "idx_partner_lead_events_lead", columnList = "lead_id, created_at"))
@Getter
@Setter
@NoArgsConstructor
public class PartnerLeadEvent extends BaseEntity {

    public enum Type { STATUS, ASSIGNEE }

    @Column(name = "lead_id", nullable = false)
    private Long leadId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private Type type;

    /** STATUS: the status name; ASSIGNEE: the admin's name (null = nobody). */
    @Column(name = "from_value", length = 80)
    private String fromValue;

    @Column(name = "to_value", length = 80)
    private String toValue;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}

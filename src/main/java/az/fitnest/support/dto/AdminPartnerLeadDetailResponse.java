package az.fitnest.support.dto;

import java.time.Instant;
import java.util.List;

/** One application with its history, newest first; the last entry is always CREATED. */
public record AdminPartnerLeadDetailResponse(AdminPartnerLeadResponse lead, List<Event> history) {

    /** type: CREATED, STATUS or ASSIGNEE; from/to as stored (status name or admin name); actor null for CREATED. */
    public record Event(String type, String from, String to, Long actorUserId, Instant at) {}
}

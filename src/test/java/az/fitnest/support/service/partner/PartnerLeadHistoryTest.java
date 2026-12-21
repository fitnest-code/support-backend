package az.fitnest.support.service.partner;

import az.fitnest.support.dto.AdminPartnerLeadDetailResponse;
import az.fitnest.support.dto.AdminPartnerLeadUpdateRequest;
import az.fitnest.support.model.entity.PartnerLead;
import az.fitnest.support.model.entity.PartnerLeadEvent;
import az.fitnest.support.model.enums.PartnerLeadStatus;
import az.fitnest.support.repository.PartnerLeadEventRepository;
import az.fitnest.support.repository.PartnerLeadRepository;
import az.fitnest.support.service.SupportNotificationMailer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PartnerLeadHistoryTest {

    private final PartnerLeadRepository leads = mock(PartnerLeadRepository.class);
    private final PartnerLeadEventRepository events = mock(PartnerLeadEventRepository.class);
    private final PartnerLeadService service = new PartnerLeadService(leads, events, mock(StringRedisTemplate.class), mock(SupportNotificationMailer.class));

    private PartnerLead lead() {
        PartnerLead lead = new PartnerLead();
        lead.setId(5L);
        lead.setStatus(PartnerLeadStatus.NEW);
        lead.setCreatedAt(Instant.parse("2026-12-01T10:00:00Z"));
        when(leads.findById(5L)).thenReturn(Optional.of(lead));
        when(leads.save(any())).thenAnswer(inv -> inv.getArgument(0));
        return lead;
    }

    @SuppressWarnings("unchecked")
    private List<PartnerLeadEvent> saved() {
        ArgumentCaptor<Iterable<PartnerLeadEvent>> captor = ArgumentCaptor.forClass(Iterable.class);
        verify(events).saveAll(captor.capture());
        List<PartnerLeadEvent> out = new ArrayList<>();
        captor.getValue().forEach(out::add);
        return out;
    }

    @Test
    void assigningANewLeadRecordsTheAdminAndTheAutomaticStatusChange() {
        lead();
        service.update(5L, new AdminPartnerLeadUpdateRequest(null, 1488L, "Kamal Paşayev", null, null), 77L);

        List<PartnerLeadEvent> changes = saved();
        assertThat(changes).extracting(PartnerLeadEvent::getType).containsExactly(PartnerLeadEvent.Type.ASSIGNEE, PartnerLeadEvent.Type.STATUS);
        assertThat(changes.get(0).getFromValue()).isNull();
        assertThat(changes.get(0).getToValue()).isEqualTo("Kamal Paşayev");
        assertThat(changes.get(1).getToValue()).isEqualTo("CONTACTED_WAITING");
        assertThat(changes).allMatch(e -> e.getActorUserId() == 77L && e.getLeadId() == 5L);
    }

    @Test
    void statusChangeKeepsFromAndTo() {
        PartnerLead lead = lead();
        lead.setStatus(PartnerLeadStatus.CONTACTED_WAITING);
        service.update(5L, new AdminPartnerLeadUpdateRequest(PartnerLeadStatus.APPROVED, null, null, null, null), 77L);

        assertThat(saved()).singleElement().satisfies(e -> {
            assertThat(e.getFromValue()).isEqualTo("CONTACTED_WAITING");
            assertThat(e.getToValue()).isEqualTo("APPROVED");
        });
    }

    @Test
    void historyEndsWithTheApplicationArriving() {
        lead();
        PartnerLeadEvent e = new PartnerLeadEvent();
        e.setType(PartnerLeadEvent.Type.STATUS);
        e.setFromValue("NEW");
        e.setToValue("APPROVED");
        e.setCreatedAt(Instant.parse("2026-12-02T10:00:00Z"));
        when(events.findAllByLeadIdOrderByCreatedAtDescIdDesc(5L)).thenReturn(List.of(e));

        AdminPartnerLeadDetailResponse detail = service.detail(5L);

        assertThat(detail.history()).extracting(AdminPartnerLeadDetailResponse.Event::type).containsExactly("STATUS", "CREATED");
        assertThat(detail.history().get(1).at()).isEqualTo(Instant.parse("2026-12-01T10:00:00Z"));
    }
}

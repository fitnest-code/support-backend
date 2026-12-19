package az.fitnest.support.landing;

import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.landing.LandingForms.BmiRequest;
import az.fitnest.support.landing.LandingForms.ContactMessage;
import az.fitnest.support.landing.LandingForms.PartnerApplication;
import az.fitnest.support.model.entity.BmiLead;
import az.fitnest.support.model.entity.LandingContactMessage;
import az.fitnest.support.model.entity.PartnerLead;
import az.fitnest.support.model.enums.BmiLeadStatus;
import az.fitnest.support.model.enums.PartnerLeadStatus;
import az.fitnest.support.repository.BmiLeadRepository;
import az.fitnest.support.repository.LandingContactMessageRepository;
import az.fitnest.support.repository.PartnerLeadRepository;
import az.fitnest.support.service.SupportNotificationMailer;
import az.fitnest.support.service.bmi.BmiLeadNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;

/** Saves what visitors send. How often one visitor may send is limited in the gateway, not here. */
@Service
@RequiredArgsConstructor
class LandingFormService {

    /** The same phone within a day is the same request sent twice: the visitor still gets "received". */
    private static final Duration DUPLICATE_WINDOW = Duration.ofHours(24);

    private final LandingContactMessageRepository messages;
    private final BmiLeadRepository bmiLeads;
    private final PartnerLeadRepository partnerLeads;
    private final SupportNotificationMailer mailer;

    void save(ContactMessage form) {
        LandingContactMessage row = new LandingContactMessage();
        row.setName(required(form.name(), 80));
        row.setEmail(BmiLeadNormalizer.optionalEmail(form.email()));
        row.setTopic(form.topic());
        // Line breaks stay, other control characters go.
        row.setMessage(form.message().replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", "").trim());
        row.setStatus("NEW");
        row.setCreatedAt(LocalDateTime.now());
        messages.save(row);
    }

    void save(BmiRequest form) {
        Instant now = Instant.now();
        String phone = BmiLeadNormalizer.phone(form.phone());
        if (bmiLeads.existsByPhoneAndCreatedAtAfter(phone, now.minus(DUPLICATE_WINDOW))) {
            return;
        }
        BmiLead row = new BmiLead();
        row.setPhone(phone);
        row.setEmail(BmiLeadNormalizer.optionalEmail(form.email()));
        row.setGoalCode(BmiLeadNormalizer.goalCode(form.goalCode()));
        row.setGoalTitle(BmiLeadNormalizer.goalTitle(form.goalTitle()));
        row.setHeightCm(form.heightCm());
        row.setWeightKg(form.weightKg());
        row.setBmi(BmiLeadNormalizer.bmi(form.heightCm(), form.weightKg()));
        row.setAge(form.age());
        row.setGender(BmiLeadNormalizer.gender(form.gender()));
        row.setStatus(BmiLeadStatus.NEW);
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        bmiLeads.save(row);
    }

    void save(PartnerApplication form) {
        Instant now = Instant.now();
        String phone = BmiLeadNormalizer.phone(form.phone());
        if (partnerLeads.existsByPhoneAndCreatedAtAfter(phone, now.minus(DUPLICATE_WINDOW))) {
            return;
        }
        PartnerLead row = new PartnerLead();
        row.setGymName(required(form.gymName(), 120));
        row.setContactName(required(form.contactName(), 80));
        row.setPhone(phone);
        row.setEmail(BmiLeadNormalizer.optionalEmail(form.email()));
        row.setActivity(required(form.activity(), 120));
        row.setStatus(PartnerLeadStatus.NEW);
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        partnerLeads.save(row);
        // The visitor does not wait for the mail server; the application is already saved.
        Thread.startVirtualThread(() -> mailer.sendPartnerApplication(row.getGymName(), row.getContactName(),
                row.getPhone(), row.getEmail(), row.getActivity()));
    }

    /** Cleaning can leave nothing of a text like "<<>>", which passed the length check. */
    private static String required(String value, int maxChars) {
        String cleaned = BmiLeadNormalizer.cleanText(value, maxChars);
        if (cleaned.length() < 2) {
            throw new BadRequestException("Invalid text");
        }
        return cleaned;
    }
}

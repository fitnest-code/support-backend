package az.fitnest.support.landing;

import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.landing.LandingForms.ContactMessage;
import az.fitnest.support.landing.LandingForms.PartnerApplication;
import az.fitnest.support.model.entity.LandingContactMessage;
import az.fitnest.support.model.entity.PartnerLead;
import az.fitnest.support.repository.BmiLeadRepository;
import az.fitnest.support.repository.LandingContactMessageRepository;
import az.fitnest.support.repository.PartnerLeadRepository;
import az.fitnest.support.service.SupportNotificationMailer;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LandingFormServiceTest {

    private final LandingContactMessageRepository messages = mock(LandingContactMessageRepository.class);
    private final PartnerLeadRepository partners = mock(PartnerLeadRepository.class);
    private final SupportNotificationMailer mailer = mock(SupportNotificationMailer.class);
    private final LandingFormService service =
            new LandingFormService(messages, mock(BmiLeadRepository.class), partners, mailer);

    @Test
    void cleansTextButKeepsLineBreaks() {
        service.save(new ContactMessage("Ay\nnur <b>", " A@B.az ", "question", "Salam\n\u0000sual < 5"));
        ArgumentCaptor<LandingContactMessage> saved = ArgumentCaptor.forClass(LandingContactMessage.class);
        verify(messages).save(saved.capture());
        assertEquals("Ay nur b", saved.getValue().getName());
        assertEquals("a@b.az", saved.getValue().getEmail());
        assertEquals("Salam\nsual < 5", saved.getValue().getMessage());
    }

    @Test
    void takesOnlyTheTopicsOfTheWebsite() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            for (String topic : List.of("question", "support", "partnership", "complaint", "suggestion", "other")) {
                assertTrue(factory.getValidator().validate(message(topic)).isEmpty(), topic);
            }
            assertFalse(factory.getValidator().validate(message("praise")).isEmpty());
        }
    }

    private static ContactMessage message(String topic) {
        return new ContactMessage("Aynur", "a@b.az", topic, "Salam");
    }

    @Test
    void savesAPartnerOnceADayAndMailsTheTeam() {
        PartnerApplication form = new PartnerApplication("Zal", "Aynur", "050 123 45 67", null, "Yoga");
        service.save(form);
        verify(partners).save(any(PartnerLead.class));
        verify(mailer, timeout(2000)).sendPartnerApplication("Zal", "Aynur", "+994501234567", null, "Yoga");
    }

    @Test
    void theSamePhoneAgainIsNotSavedTwice() {
        when(partners.existsByPhoneAndCreatedAtAfter(eq("+994501234567"), any())).thenReturn(true);
        service.save(new PartnerApplication("Zal", "Aynur", "0501234567", null, "Yoga"));
        verify(partners, never()).save(any());
    }

    @Test
    void refusesANameThatIsEmptyAfterCleaning() {
        assertThrows(BadRequestException.class,
                () -> service.save(new PartnerApplication("<<>>", "Aynur", "0501234567", null, "Yoga")));
    }
}

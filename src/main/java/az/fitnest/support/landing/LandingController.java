package az.fitnest.support.landing;

import az.fitnest.support.client.StorageGrpcClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.Duration;

@Slf4j
@RestController
@RequestMapping("/landing/v1")
@RequiredArgsConstructor
@Tag(name = "Landing v1", description = "Questions, contact details and forms of the website. lang = az | en | ru.")
class LandingController {

    private static final CacheControl ONE_MINUTE =
            CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic().staleWhileRevalidate(Duration.ofMinutes(1));

    private final LandingContentService content;
    private final LandingFormService forms;
    private final StorageGrpcClient storage;

    @GetMapping("/faqs")
    @Operation(summary = "Questions and answers")
    ResponseEntity<LandingContent.Faqs> faqs(@RequestParam(defaultValue = "az") String lang) {
        return ResponseEntity.ok().cacheControl(ONE_MINUTE).body(content.faqs(LandingLanguage.from(lang)));
    }

    @GetMapping("/faqs/images/{fileId:[1-9][0-9]{0,18}}")
    @Operation(summary = "Picture of a category", description = "404 for every other file.")
    void faqImage(@PathVariable String fileId, HttpServletResponse response) throws IOException {
        LandingImageOutput output = new LandingImageOutput(response);
        if (content.isPublicImage(fileId)) {
            try {
                storage.download(fileId, output);
            } catch (IOException | RuntimeException e) {
                if (output.isStarted()) {
                    // Half a picture is already sent: breaking the connection keeps it out of caches.
                    throw e;
                }
                log.warn("FAQ picture {} could not be read", fileId, e);
            }
        }
        if (!output.isStarted()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @GetMapping("/contact")
    @Operation(summary = "Email and phone for the footer")
    ResponseEntity<LandingContent.Contact> contact() {
        return ResponseEntity.ok().cacheControl(ONE_MINUTE).body(content.contact());
    }

    @PostMapping("/contact-messages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Contact and corporate form")
    void contactMessage(@Valid @RequestBody LandingForms.ContactMessage form) {
        forms.save(form);
    }

    @PostMapping("/bmi-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Call-back request from the BMI page")
    void bmiRequest(@Valid @RequestBody LandingForms.BmiRequest form) {
        forms.save(form);
    }

    @PostMapping("/partner-applications")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Partner application")
    void partnerApplication(@Valid @RequestBody LandingForms.PartnerApplication form) {
        forms.save(form);
    }
}

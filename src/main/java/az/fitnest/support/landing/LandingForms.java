package az.fitnest.support.landing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** What visitors can send from the website. */
public final class LandingForms {

    private LandingForms() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContactMessage(
            @NotBlank @Size(min = 2, max = 80) String name,
            @NotBlank @Email @Size(max = 120) String email,
            @NotNull @Pattern(regexp = "question|support|partnership|complaint|suggestion|other") String topic,
            @NotBlank @Size(min = 2, max = 2000) String message
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BmiRequest(
            @NotBlank @Size(max = 20) String phone,
            @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 2, max = 255) String goalCode,
            @NotBlank @Size(min = 2, max = 500) String goalTitle,
            @NotNull @DecimalMin("80") @DecimalMax("250") BigDecimal heightCm,
            @NotNull @DecimalMin("25") @DecimalMax("300") BigDecimal weightKg,
            @Min(10) @Max(100) Integer age,
            @Size(max = 16) String gender,
            @NotNull @AssertTrue Boolean consent
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PartnerApplication(
            @NotBlank @Size(min = 2, max = 120) String gymName,
            @NotBlank @Size(min = 2, max = 80) String contactName,
            @NotBlank @Size(max = 20) String phone,
            @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 2, max = 120) String activity
    ) {
    }
}

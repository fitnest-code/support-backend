package az.fitnest.support.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** "Birbank terms and rules" screen: the admin request body, the stored JSON and the mobile response. */
public record BolOdeTermsContent(
        @NotBlank @Size(max = 200) String title,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Section> sections
) {
    public record Section(
            @NotBlank @Size(max = 200) String heading,
            // Mobile contract: the key is present even when null (the service default is NON_NULL).
            @JsonInclude(JsonInclude.Include.ALWAYS) @Size(max = 200) String subtitle,
            @NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 1000) String> items
    ) {
    }
}

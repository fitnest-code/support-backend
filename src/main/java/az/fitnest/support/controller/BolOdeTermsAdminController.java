package az.fitnest.support.controller;

import az.fitnest.support.dto.BolOdeTermsContent;
import az.fitnest.support.service.BolOdeTermsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Content Admin")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class BolOdeTermsAdminController {

    private final BolOdeTermsService service;

    @Operation(summary = "Birbank şərtlər və qaydaları yenilə")
    @PutMapping("/api/v1/admin/support/content/bol-ode-terms")
    public BolOdeTermsContent update(@RequestParam(required = false) String lang,
                                     @Valid @RequestBody BolOdeTermsContent content,
                                     Authentication authentication) {
        return service.save(lang, content, (Long) authentication.getPrincipal());
    }
}

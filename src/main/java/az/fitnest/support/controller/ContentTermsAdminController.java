package az.fitnest.support.controller;

import az.fitnest.support.dto.TermsContent;
import az.fitnest.support.model.enums.TermsPage;
import az.fitnest.support.service.ContentTermsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Content Admin")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class ContentTermsAdminController {

    private final ContentTermsService service;

    @Operation(summary = "Bank şərtləri və qaydalarını yenilə")
    @PutMapping("/api/v1/admin/support/content/{page}")
    public TermsContent update(@PathVariable String page,
                               @RequestParam(required = false) String lang,
                               @Valid @RequestBody TermsContent content,
                               Authentication authentication) {
        return service.save(TermsPage.of(page), lang, content, (Long) authentication.getPrincipal());
    }
}

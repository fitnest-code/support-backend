package az.fitnest.support.controller;

import az.fitnest.support.dto.TermsContent;
import az.fitnest.support.model.enums.TermsPage;
import az.fitnest.support.service.ContentTermsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequiredArgsConstructor
@Tag(name = "Content", description = "Static screen texts")
@SecurityRequirement(name = "bearerAuth")
public class ContentTermsController {

    // Private: the request is authenticated, so shared caches must not store it.
    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate();

    private final ContentTermsService service;

    @Operation(summary = "Bank şərtləri və qaydaları",
            description = "page: bol-ode-terms (Birbank) və ya abb-bnpl-terms (ABB)")
    @GetMapping("/api/v1/support/content/{page}")
    public ResponseEntity<TermsContent> get(
            @PathVariable String page,
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            Authentication authentication) {
        ContentTermsService.Published terms = service.get(TermsPage.of(page), acceptLanguage, (Long) authentication.getPrincipal());
        // Spring answers 304 by itself when If-None-Match matches the ETag.
        return ResponseEntity.ok()
                .cacheControl(CACHE)
                .varyBy(HttpHeaders.ACCEPT_LANGUAGE)
                .eTag(terms.etag())
                .body(terms.content());
    }
}

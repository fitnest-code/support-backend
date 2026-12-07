package az.fitnest.support.controller;

import az.fitnest.support.dto.BolOdeTermsContent;
import az.fitnest.support.service.BolOdeTermsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequiredArgsConstructor
@Tag(name = "Content", description = "Public static screen texts")
public class BolOdeTermsController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(5))
            .cachePublic()
            .staleWhileRevalidate(Duration.ofMinutes(5));

    private final BolOdeTermsService service;

    @Operation(summary = "Birbank şərtlər və qaydalar (public)")
    @GetMapping("/api/v1/support/content/bol-ode-terms")
    public ResponseEntity<BolOdeTermsContent> get(@RequestParam(required = false) String lang) {
        BolOdeTermsService.Published terms = service.get(lang);
        // Spring answers 304 by itself when If-None-Match matches the ETag.
        return ResponseEntity.ok().cacheControl(CACHE).eTag(terms.etag()).body(terms.content());
    }
}

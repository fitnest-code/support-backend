package az.fitnest.support.model.enums;

import az.fitnest.support.exception.ResourceNotFoundException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/** Bank terms screens. A new one needs a line here, content/{path}-az.json and a gateway route. */
@Getter
@RequiredArgsConstructor
public enum TermsPage {
    BOL_ODE("bol-ode-terms"),
    ABB_BNPL("abb-bnpl-terms");

    private final String path;

    public static TermsPage of(String path) {
        return Arrays.stream(values()).filter(page -> page.path.equals(path)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Səhifə tapılmadı"));
    }
}

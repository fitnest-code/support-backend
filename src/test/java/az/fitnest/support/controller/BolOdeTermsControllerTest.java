package az.fitnest.support.controller;

import az.fitnest.support.model.entity.BolOdeTerms;
import az.fitnest.support.repository.BolOdeTermsRepository;
import az.fitnest.support.service.BolOdeTermsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BolOdeTermsControllerTest {

    private static final String PUBLIC_URL = "/api/v1/support/content/bol-ode-terms";
    private static final String ADMIN_URL = "/api/v1/admin/support/content/bol-ode-terms";

    private final BolOdeTermsRepository repository = mock(BolOdeTermsRepository.class);
    private final BolOdeTermsService service = new BolOdeTermsService(repository, JsonMapper.builder().build());
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new BolOdeTermsController(service), new BolOdeTermsAdminController(service)).build();
    private String seed;

    @BeforeEach
    void storeSeed() throws Exception {
        seed = new ClassPathResource("content/bol-ode-terms-az.json").getContentAsString(StandardCharsets.UTF_8);
        BolOdeTerms terms = new BolOdeTerms("az");
        terms.setContent(seed);
        when(repository.findByLanguage("az")).thenReturn(Optional.of(terms));
    }

    @Test
    void returnsAllSectionsInOrderWithCacheHeaders() throws Exception {
        mvc.perform(get(PUBLIC_URL))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=300, public, stale-while-revalidate=300"))
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.sections.length()").value(5))
                .andExpect(jsonPath("$.sections[0].heading").value("Şərtlər"))
                .andExpect(jsonPath("$.sections[2].subtitle").value("FitNest tətbiqində"))
                .andExpect(jsonPath("$.sections[4].heading").value("Ödəniş"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"subtitle\":null")));
    }

    @Test
    void matchingEtagGives304AndUntranslatedLanguageFallsBack() throws Exception {
        String etag = mvc.perform(get(PUBLIC_URL).param("lang", "RU"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("ETag");

        mvc.perform(get(PUBLIC_URL).header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    void adminUpdateStoresTheNewText() throws Exception {
        mvc.perform(put(ADMIN_URL)
                        .principal(new UsernamePasswordAuthenticationToken(7L, null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(seed.replace("50 – 400 AZN", "50 – 500 AZN")))
                .andExpect(status().isOk());

        ArgumentCaptor<BolOdeTerms> saved = ArgumentCaptor.forClass(BolOdeTerms.class);
        verify(repository).save(saved.capture());
        assertTrue(saved.getValue().getContent().contains("50 – 500 AZN"));
    }

    @Test
    void adminUpdateRejectsBlankItem() throws Exception {
        mvc.perform(put(ADMIN_URL)
                        .principal(new UsernamePasswordAuthenticationToken(7L, null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"sections\":[{\"heading\":\"h\",\"items\":[\" \"]}]}"))
                .andExpect(status().isBadRequest());

        verify(repository, never()).save(any());
    }
}

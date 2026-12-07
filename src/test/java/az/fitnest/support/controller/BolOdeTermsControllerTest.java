package az.fitnest.support.controller;

import az.fitnest.support.client.UserServiceGrpcClient;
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
    private final UserServiceGrpcClient userClient = mock(UserServiceGrpcClient.class);
    private final BolOdeTermsService service =
            new BolOdeTermsService(repository, JsonMapper.builder().build(), userClient);
    private static final UsernamePasswordAuthenticationToken USER = new UsernamePasswordAuthenticationToken(7L, null);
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
    void returnsAllSectionsInOrderWithPrivateCacheHeaders() throws Exception {
        mvc.perform(get(PUBLIC_URL).principal(USER).header("Accept-Language", "az"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=300, private"))
                .andExpect(header().string("Vary", "Accept-Language"))
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.sections.length()").value(5))
                .andExpect(jsonPath("$.sections[0].heading").value("Şərtlər"))
                .andExpect(jsonPath("$.sections[2].subtitle").value("FitNest tətbiqində"))
                .andExpect(jsonPath("$.sections[4].heading").value("Ödəniş"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"subtitle\":null")));
    }

    @Test
    void supportedHeaderWinsWithoutLookingUpTheUser() throws Exception {
        mvc.perform(get(PUBLIC_URL).principal(USER).header("Accept-Language", "ru-RU,ru;q=0.9"))
                .andExpect(status().isOk());

        verify(repository).findByLanguage("ru");
        verifyNoInteractions(userClient);
    }

    @Test
    void unsupportedHeaderUsesTheUsersSavedLanguage() throws Exception {
        when(userClient.getUserLanguage(7L)).thenReturn("EN");

        mvc.perform(get(PUBLIC_URL).principal(USER).header("Accept-Language", "tr"))
                .andExpect(status().isOk());

        verify(repository).findByLanguage("en");
    }

    @Test
    void failedUserLookupStillServesAzerbaijaniAndHonoursEtag() throws Exception {
        when(userClient.getUserLanguage(7L))
                .thenThrow(new io.grpc.StatusRuntimeException(io.grpc.Status.DEADLINE_EXCEEDED));
        String etag = mvc.perform(get(PUBLIC_URL).principal(USER))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("ETag");

        mvc.perform(get(PUBLIC_URL).principal(USER).header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    void adminUpdateStoresTheNewText() throws Exception {
        mvc.perform(put(ADMIN_URL)
                        .principal(USER)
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
                        .principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"sections\":[{\"heading\":\"h\",\"items\":[\" \"]}]}"))
                .andExpect(status().isBadRequest());

        verify(repository, never()).save(any());
    }
}

package az.fitnest.support.controller;

import az.fitnest.support.client.UserServiceGrpcClient;
import az.fitnest.support.exception.ResourceNotFoundException;
import az.fitnest.support.landing.LandingCache;
import az.fitnest.support.model.entity.ContentTerms;
import az.fitnest.support.model.enums.TermsPage;
import az.fitnest.support.repository.ContentTermsRepository;
import az.fitnest.support.service.ContentTermsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ContentTermsControllerTest {

    private static final String CONTENT_URL = "/api/v1/support/content/";
    private static final String BOL_ODE_URL = CONTENT_URL + "bol-ode-terms";
    private static final String ABB_ADMIN_URL = "/api/v1/admin/support/content/abb-bnpl-terms";
    private static final UsernamePasswordAuthenticationToken USER = new UsernamePasswordAuthenticationToken(7L, null);

    private final ContentTermsRepository repository = mock(ContentTermsRepository.class);
    private final UserServiceGrpcClient userClient = mock(UserServiceGrpcClient.class);
    private final LandingCache cache = new LandingCache();
    private final ContentTermsService service =
            new ContentTermsService(repository, JsonMapper.builder().build(), userClient, cache);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new ContentTermsController(service), new ContentTermsAdminController(service)).build();
    private String abbText;

    @BeforeEach
    void readAbbText() throws Exception {
        abbText = new ClassPathResource("content/abb-bnpl-terms-az.json").getContentAsString(StandardCharsets.UTF_8);
    }

    private static ContentTerms row(String page, String language, String title) {
        ContentTerms row = new ContentTerms(page, language);
        row.setContent("{\"title\":\"" + title + "\",\"sections\":[]}");
        return row;
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "bol-ode-terms|5|Birbank — İndi al, sonra ödə", "abb-bnpl-terms|4|ABB — İndi al, sonra ödə"})
    void eachPageHasItsOwnTextInOrderWithPrivateCacheHeaders(String page, int sections, String title) throws Exception {
        mvc.perform(get(CONTENT_URL + page).principal(USER).header("Accept-Language", "az"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=300, private"))
                .andExpect(header().string("Vary", "Accept-Language"))
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.sections.length()").value(sections))
                .andExpect(jsonPath("$.sections[0].heading").value("Şərtlər"))
                .andExpect(jsonPath("$.sections[" + (sections - 1) + "].heading").value("Ödəniş"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"subtitle\":null")));
    }

    @Test
    void repeatedReadsUseOneQueryAndNoUserLookup() throws Exception {
        String etag = mvc.perform(get(BOL_ODE_URL).principal(USER))
                .andReturn().getResponse().getHeader("ETag");
        mvc.perform(get(BOL_ODE_URL).principal(USER).header("If-None-Match", etag))
                .andExpect(status().isNotModified());

        verify(repository, times(1)).findByPage("bol-ode-terms");
        verifyNoInteractions(userClient);
    }

    @Test
    void savedTextReplacesTheBuiltInOneAfterTheCacheIsCleared() throws Exception {
        mvc.perform(get(BOL_ODE_URL).principal(USER)).andExpect(status().isOk());
        when(repository.findByPage("bol-ode-terms")).thenReturn(List.of(row("bol-ode-terms", "az", "Yeni")));
        cache.clear();

        mvc.perform(get(BOL_ODE_URL).principal(USER)).andExpect(jsonPath("$.title").value("Yeni"));
    }

    @Test
    void languageComesFromTheHeaderThenTheUserThenAzerbaijani() throws Exception {
        when(repository.findByPage("bol-ode-terms")).thenReturn(List.of(
                row("bol-ode-terms", "az", "AZ"), row("bol-ode-terms", "en", "EN")));

        mvc.perform(get(BOL_ODE_URL).principal(USER).header("Accept-Language", "en-US,en;q=0.9"))
                .andExpect(jsonPath("$.title").value("EN"));
        mvc.perform(get(BOL_ODE_URL).principal(USER).header("Accept-Language", "ru"))
                .andExpect(jsonPath("$.title").value("AZ"));
        verifyNoInteractions(userClient);

        when(userClient.getUserLanguage(7L)).thenReturn("EN")
                .thenThrow(new io.grpc.StatusRuntimeException(io.grpc.Status.DEADLINE_EXCEEDED));
        mvc.perform(get(BOL_ODE_URL).principal(USER).header("Accept-Language", "tr"))
                .andExpect(jsonPath("$.title").value("EN"));
        mvc.perform(get(BOL_ODE_URL).principal(USER))
                .andExpect(jsonPath("$.title").value("AZ"));
    }

    @Test
    void adminUpdateStoresTheNewTextForThatPageOnly() throws Exception {
        mvc.perform(put(ABB_ADMIN_URL)
                        .principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(abbText.replace("100 – 5000 AZN", "100 – 6000 AZN")))
                .andExpect(status().isOk());

        ArgumentCaptor<ContentTerms> saved = ArgumentCaptor.forClass(ContentTerms.class);
        verify(repository).save(saved.capture());
        assertEquals("abb-bnpl-terms", saved.getValue().getPage());
        assertTrue(saved.getValue().getContent().contains("100 – 6000 AZN"));
    }

    @Test
    void adminUpdateRejectsBlankItem() throws Exception {
        mvc.perform(put(ABB_ADMIN_URL)
                        .principal(USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"sections\":[{\"heading\":\"h\",\"items\":[\" \"]}]}"))
                .andExpect(status().isBadRequest());

        verify(repository, never()).save(any());
    }

    @Test
    void unknownPageIsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> TermsPage.of("other"));
    }
}

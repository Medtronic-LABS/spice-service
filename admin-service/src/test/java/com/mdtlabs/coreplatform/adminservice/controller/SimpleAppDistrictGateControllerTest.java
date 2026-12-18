package com.mdtlabs.coreplatform.adminservice.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppDistrictGateResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppDistrictGateService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p>
 * The district gate endpoints over HTTP: paths, status codes, content type, the body limit and the one error shape.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
class SimpleAppDistrictGateControllerTest {

    private static final String BASE = "/simpleapp-integration/district-gates";
    private static final String BODY = "{\"mode\":\"LIVE\",\"reason\":\"go-live\"}";

    private SimpleAppDistrictGateService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.SUPER_ADMIN);
        service = mock(SimpleAppDistrictGateService.class);
        mvc = MockMvcBuilders.standaloneSetup(new SimpleAppDistrictGateController(service))
                .setControllerAdvice(new SimpleAppIntegrationExceptionHandler()).build();
    }

    @AfterEach
    void signOut() {
        SimpleAppOperatorUsers.signOut();
    }

    @Test
    void aNonSuperAdmin_isRefusedBeforeTheBodyIsRead() throws Exception {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.NURSE);

        mvc.perform(put(BASE + "/47").contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    private static SimpleAppDistrictGateResponse live(Boolean changed, Integer released) {
        return new SimpleAppDistrictGateResponse(47, "KHULNA", "LIVE", true, "admin.user", "go-live", "2026-11-24T11:00:00Z",
                "2026-11-20T18:00:00Z", "admin.user", "export", "2026-11-24T10:00:00Z", changed, released);
    }

    @Test
    void putSetsTheGate_andAnswersWithTheGate_changedAndReleasedRows() throws Exception {
        when(service.setGate(eq("47"), any())).thenReturn(live(true, 5));

        mvc.perform(put(BASE + "/47").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.partition_id").value(47))
                .andExpect(jsonPath("$.district_code").value("KHULNA"))
                .andExpect(jsonPath("$.mode").value("LIVE"))
                .andExpect(jsonPath("$.configured").value(true))
                .andExpect(jsonPath("$.migration_cutoff").value("2026-11-20T18:00:00Z"))
                .andExpect(jsonPath("$.changed").value(true))
                .andExpect(jsonPath("$.released_rows").value(5));
        verify(service).setGate("47", BODY.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void postCreatesTheGate_with201() throws Exception {
        String body = "{\"partition_id\":47,\"mode\":\"LIVE\",\"reason\":\"go-live\"}";
        when(service.createGate(any())).thenReturn(live(true, 2));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.partition_id").value(47))
                .andExpect(jsonPath("$.released_rows").value(2));
        verify(service).createGate(body.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void postForADistrictThatHasAGate_is409_withItsCode() throws Exception {
        when(service.createGate(any())).thenThrow(new SimpleAppIntegrationException(HttpStatus.CONFLICT,
                SimpleAppDistrictGateConstants.ERR_GATE_EXISTS, "District 47 already has a gate"));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value(SimpleAppDistrictGateConstants.ERR_GATE_EXISTS));
    }

    @Test
    void postNeedsJson_andThereIsNoSingleGateRead() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.TEXT_PLAIN).content("{}")).andExpect(status().isUnsupportedMediaType());
        mvc.perform(get(BASE + "/47")).andExpect(status().isMethodNotAllowed());
        verify(service, never()).createGate(any());
    }

    @Test
    void getWithoutAPartition_listsEveryGate() throws Exception {
        when(service.getGates()).thenReturn(List.of(live(null, null)));

        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$[0].partition_id").value(47));
    }

    @Test
    void aBodyThatIsNotJson_is415_withTheErrorShape_andTheServiceIsNotCalled() throws Exception {
        mvc.perform(put(BASE + "/47").contentType(MediaType.TEXT_PLAIN).content(BODY))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE));
        mvc.perform(put(BASE + "/47").content(BODY)).andExpect(status().isUnsupportedMediaType());
        mvc.perform(put(BASE + "/47").contentType("not a type").content(BODY)).andExpect(status().isUnsupportedMediaType());
        verify(service, never()).setGate(any(), any());
    }

    @Test
    void anOversizedBody_is413() throws Exception {
        mvc.perform(put(BASE + "/47").contentType(MediaType.APPLICATION_JSON).content("x".repeat(9000)))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_BODY_TOO_LARGE));
    }

    @Test
    void aServiceRefusal_keepsItsStatusAndCode() throws Exception {
        when(service.setGate(eq("999"), any())).thenThrow(new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No district has the code 999"));

        mvc.perform(put(BASE + "/999").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_NOT_FOUND))
                .andExpect(jsonPath("$.error.message").value("No district has the code 999"));
    }

    @Test
    void anUnexpectedFailure_is500_withAGenericMessage() throws Exception {
        when(service.getGates()).thenThrow(new IllegalStateException("database down"));

        mvc.perform(get(BASE))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_INTERNAL))
                .andExpect(jsonPath("$.error.message").value(SimpleAppIntegrationConstants.MSG_INTERNAL));
    }
}

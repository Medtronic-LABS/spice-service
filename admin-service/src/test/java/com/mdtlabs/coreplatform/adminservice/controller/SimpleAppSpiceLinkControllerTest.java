package com.mdtlabs.coreplatform.adminservice.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppSpiceLinkService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimpleAppSpiceLinkControllerTest {

    private static final String BASE = "/simpleapp-integration/spice-patients";
    private static final String BODY = "{\"partition_id\":49,\"dry_run\":true,\"records\":[]}";

    private SimpleAppSpiceLinkService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.SUPER_ADMIN);
        service = mock(SimpleAppSpiceLinkService.class);
        mvc = MockMvcBuilders.standaloneSetup(new SimpleAppSpiceLinkController(service, 200))
                .setControllerAdvice(new SimpleAppIntegrationExceptionHandler()).build();
    }

    @AfterEach
    void signOut() {
        SimpleAppOperatorUsers.signOut();
    }

    @Test
    void aNonSuperAdmin_isRefusedBeforeTheBodyIsRead() throws Exception {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.NURSE);

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void postUploadsTheBody_andAnswers200WithTheReport() throws Exception {
        when(service.upload(any())).thenReturn(new SimpleAppSpiceUploadResponse(49, "Kurigram", true, 0, Map.of("LINKED", 0L), Map.of(),
                List.of(), null, null));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partition_id").value(49))
                .andExpect(jsonPath("$.district").value("Kurigram"))
                .andExpect(jsonPath("$.dry_run").value(true));
        verify(service).upload(BODY.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void getReturnsTheDistrictReport_withFiltersAndPaging() throws Exception {
        when(service.getReport("49", "INVALID", "NO_UHIS_PATIENT", 10, 5)).thenReturn(new SimpleAppSpiceReportResponse(49, "Kurigram",
                Map.of("INVALID:NO_UHIS_PATIENT", 1L), "INVALID", "NO_UHIS_PATIENT", 10, 5, List.of()));

        mvc.perform(get(BASE + "/49").param("status", "INVALID").param("error_code", "NO_UHIS_PATIENT").param("offset", "10")
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status_counts['INVALID:NO_UHIS_PATIENT']").value(1))
                .andExpect(jsonPath("$.error_code").value("NO_UHIS_PATIENT"));
    }

    @Test
    void thereIsNoApprovalEndpoint() throws Exception {
        mvc.perform(post(BASE + "/49/approve").contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"ok\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyJsonIsAccepted() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE));
        mvc.perform(post(BASE).content("x")).andExpect(status().isUnsupportedMediaType());
        mvc.perform(post(BASE).contentType("not a type")).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void aBodyOverTheLimit_isRefused() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"x\":\"" + "a".repeat(300) + "\"}"))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_BODY_TOO_LARGE));
    }

    @Test
    void aServiceRefusalKeepsItsStatus() throws Exception {
        when(service.upload(any())).thenThrow(new SimpleAppIntegrationException(HttpStatus.FORBIDDEN, SimpleAppIntegrationConstants.ERR_FORBIDDEN, "no"));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_FORBIDDEN));
    }
}

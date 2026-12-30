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
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppSpiceFacilityService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimpleAppSpiceFacilityControllerTest {

    private static final String BASE = "/simpleapp-integration";
    private static final String BODY = "{\"partition_id\":49,\"records\":[]}";

    private SimpleAppSpiceFacilityService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.SUPER_ADMIN);
        service = mock(SimpleAppSpiceFacilityService.class);
        mvc = MockMvcBuilders.standaloneSetup(new SimpleAppSpiceFacilityController(service, 200))
                .setControllerAdvice(new SimpleAppIntegrationExceptionHandler()).build();
    }

    @AfterEach
    void signOut() {
        SimpleAppOperatorUsers.signOut();
    }

    @Test
    void aNonSuperAdmin_isRefusedBeforeTheBodyIsRead() throws Exception {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.NURSE);

        mvc.perform(post(BASE + "/spice-facilities").contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void postUploadsTheBody_andAnswers200WithTheReport() throws Exception {
        when(service.upload(any())).thenReturn(new SimpleAppSpiceUploadResponse(49, "Kurigram", false, 0, Map.of(), Map.of(), List.of(), 0, null));

        mvc.perform(post(BASE + "/spice-facilities").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partition_id").value(49))
                .andExpect(jsonPath("$.dry_run").value(false))
                .andExpect(jsonPath("$.released_rows").value(0));
        verify(service).upload(BODY.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void getReturnsTheDistrictReport() throws Exception {
        when(service.getReport("49", null, null, null, null)).thenReturn(new SimpleAppSpiceReportResponse(49, "Kurigram",
                Map.of("VALIDATED", 4L), null, null, 0, 100, List.of()));

        mvc.perform(get(BASE + "/spice-facilities/49")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status_counts.VALIDATED").value(4))
                .andExpect(jsonPath("$.loaded_by").doesNotExist());
    }

    @Test
    void thereIsNoApprovalEndpoint() throws Exception {
        mvc.perform(post(BASE + "/spice-facilities/49/approve").contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"ok\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyJsonIsAccepted_andTheSizeIsLimited() throws Exception {
        mvc.perform(post(BASE + "/spice-facilities").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE));
        mvc.perform(post(BASE + "/spice-facilities").contentType(MediaType.APPLICATION_JSON).content("{\"x\":\"" + "a".repeat(300) + "\"}"))
                .andExpect(status().isContentTooLarge());
    }

    @Test
    void theExportIsACsvAttachment_filteredByDistrict() throws Exception {
        when(service.exportUnmappedFacilitiesCsv(49)).thenReturn("uhis_organization_id\r\n600\r\n");

        mvc.perform(get(BASE + "/facilities/unmapped").param("partition_id", "49"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andExpect(content().string("uhis_organization_id\r\n600\r\n"));
    }

    @Test
    void theExportWithoutADistrictCoversAll() throws Exception {
        when(service.exportUnmappedFacilitiesCsv(null)).thenReturn("h\r\n");

        mvc.perform(get(BASE + "/facilities/unmapped")).andExpect(status().isOk());
        verify(service).exportUnmappedFacilitiesCsv(null);
    }

    @Test
    void aMalformedDistrictIsRefused() throws Exception {
        for (String bad : List.of("abc", "-1", "0", "99999999999")) {
            mvc.perform(get(BASE + "/facilities/unmapped").param("partition_id", bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_INVALID_REQUEST));
        }
        verify(service, never()).exportUnmappedFacilitiesCsv(anyInt());
    }

    @Test
    void aNonSuperAdminIsRefused() throws Exception {
        when(service.exportUnmappedFacilitiesCsv(any())).thenThrow(
                new SimpleAppIntegrationException(HttpStatus.FORBIDDEN, SimpleAppIntegrationConstants.ERR_FORBIDDEN, "no"));

        mvc.perform(get(BASE + "/facilities/unmapped"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_FORBIDDEN));
    }
}

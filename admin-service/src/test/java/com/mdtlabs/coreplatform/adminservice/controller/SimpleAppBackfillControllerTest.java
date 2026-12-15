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

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppBackfillConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppBackfillService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimpleAppBackfillControllerTest {

    private static final String BASE = "/simpleapp-integration/backfills";
    private static final String BODY = "{\"partition_id\":27,\"reason\":\"r\"}";

    private SimpleAppBackfillService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.SUPER_ADMIN);
        service = mock(SimpleAppBackfillService.class);
        mvc = MockMvcBuilders.standaloneSetup(new SimpleAppBackfillController(service, 200))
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

    private static SimpleAppBackfillRunResponse run(String status) {
        return new SimpleAppBackfillRunResponse(12, 27, List.of("Patient"), status, 500, 0, "superuser", "r", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                null, "t", "t", null);
    }

    @Test
    void postRequestsTheBackfill_andAnswers202() throws Exception {
        when(service.request(any())).thenReturn(run("REQUESTED"));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.run_id").value(12))
                .andExpect(jsonPath("$.status").value("REQUESTED"));
        verify(service).request(BODY.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void getReturnsTheRun_andTheList() throws Exception {
        when(service.getRun("12")).thenReturn(run("RUNNING"));
        when(service.listRuns("27", 5)).thenReturn(List.of(run("COMPLETED")));

        mvc.perform(get(BASE + "/12")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RUNNING"));
        mvc.perform(get(BASE).param("partition_id", "27").param("limit", "5"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }

    @Test
    void onlyJsonIsAccepted_andRefusalsKeepTheirStatus() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.TEXT_PLAIN).content("x")).andExpect(status().isUnsupportedMediaType());

        when(service.request(any())).thenThrow(new SimpleAppIntegrationException(HttpStatus.CONFLICT,
                SimpleAppBackfillConstants.ERR_BACKFILL_IN_PROGRESS, "busy"));
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value(SimpleAppBackfillConstants.ERR_BACKFILL_IN_PROGRESS));

        when(service.getRun("1")).thenThrow(new SimpleAppIntegrationException(HttpStatus.FORBIDDEN, SimpleAppIntegrationConstants.ERR_FORBIDDEN, "no"));
        mvc.perform(get(BASE + "/1")).andExpect(status().isForbidden());
    }
}

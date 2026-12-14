package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppOutboxService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimpleAppOutboxControllerTest {

    private static final String ROW = "/simpleapp-integration/outbox/10";
    private static final String BULK = "/simpleapp-integration/outbox/bulk-reprocess";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private SimpleAppOutboxService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.SUPER_ADMIN);
        service = mock(SimpleAppOutboxService.class);
        mvc = MockMvcBuilders.standaloneSetup(new SimpleAppOutboxController(service))
                .setControllerAdvice(new SimpleAppIntegrationExceptionHandler()).build();
    }

    @AfterEach
    void signOut() {
        SimpleAppOperatorUsers.signOut();
    }

    @Test
    void aNonSuperAdmin_isRefusedBeforeTheBodyIsRead() throws Exception {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.NURSE);

        mvc.perform(post(ROW + "/reprocess").contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());
        mvc.perform(post(ROW + "/confirm-delivered").contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());
        mvc.perform(post(BULK).contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void getAnswersTheRow() throws Exception {
        when(service.get("10")).thenReturn(objectMapper.readTree("{\"outbox_id\":10,\"status\":\"UNCONFIRMED\",\"dispatched_version\":4}"));

        mvc.perform(get(ROW)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNCONFIRMED"))
                .andExpect(jsonPath("$.dispatched_version").value(4));
    }

    @Test
    void reprocessPassesTheBody() throws Exception {
        String body = "{\"reason\":\"resend\",\"acknowledge_duplicate_risk\":true}";
        when(service.reprocess(eq("10"), any())).thenReturn(objectMapper.readTree("{\"outbox_id\":10,\"status\":\"PENDING\"}"));

        mvc.perform(post(ROW + "/reprocess").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));

        verify(service).reprocess(eq("10"), argThat(bytes -> new String(bytes).equals(body)));
    }

    @Test
    void bulkReprocessPassesTheBody_andAnswersThePage() throws Exception {
        String body = "{\"status\":\"UNCONFIRMED\",\"reason\":\"SimpleApp outage\",\"acknowledge_duplicate_risk\":true}";
        when(service.bulkReprocess(any())).thenReturn(objectMapper.readTree("{\"requeued\":50,\"refused\":0,\"last_outbox_id\":77,\"more\":true}"));

        mvc.perform(post(BULK).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.last_outbox_id").value(77)).andExpect(jsonPath("$.more").value(true));

        verify(service).bulkReprocess(argThat(bytes -> new String(bytes).equals(body)));
    }

    @Test
    void confirmDeliveredPassesTheBody() throws Exception {
        when(service.confirmDelivered(eq("10"), any())).thenReturn(objectMapper.readTree("{\"outbox_id\":10,\"status\":\"SUCCESS\"}"));

        mvc.perform(post(ROW + "/confirm-delivered").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"v4 seen\",\"delivered_version\":4}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void aBodyThatIsNotJson_orTooLarge_isRefusedBeforeTheService() throws Exception {
        mvc.perform(post(ROW + "/reprocess").contentType(MediaType.TEXT_PLAIN).content("reason"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post(ROW + "/reprocess").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"" + "x".repeat(20_000) + "\"}"))
                .andExpect(status().isPayloadTooLarge());

        verify(service, never()).reprocess(any(), any());
    }

    @Test
    void aRefusalHasTheSharedErrorShape_withTheBlocker() throws Exception {
        when(service.reprocess(eq("10"), any())).thenThrow(new SimpleAppIntegrationException(HttpStatus.CONFLICT, "PREREQUISITE_FAILED",
                "Outbox record 10 is still blocked", List.of("MAPPING_MISSING")));

        mvc.perform(post(ROW + "/reprocess").contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"r\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("PREREQUISITE_FAILED"))
                .andExpect(jsonPath("$.error.details[0]").value("MAPPING_MISSING"));
    }

    @Test
    void anUnexpectedFailureIs500_withoutItsText() throws Exception {
        when(service.get("10")).thenThrow(new IllegalStateException("secret detail"));

        mvc.perform(get(ROW)).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_INTERNAL))
                .andExpect(jsonPath("$.error.message").value(SimpleAppIntegrationConstants.MSG_INTERNAL));
    }
}

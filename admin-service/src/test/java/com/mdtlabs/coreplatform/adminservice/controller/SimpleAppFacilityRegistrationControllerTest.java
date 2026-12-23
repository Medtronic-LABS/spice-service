package com.mdtlabs.coreplatform.adminservice.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppFacilityRegistrationResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppFacilityRegistrationService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimpleAppFacilityRegistrationControllerTest {

    private static final String PATH = "/simpleapp-integration/facilities/888341/simpleapp-registration";
    private static final String BODY = "{\"simpleapp_facility_id\":\"927002\",\"reason\":\"created in the SimpleApp dashboard\"}";

    private SimpleAppFacilityRegistrationService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.SUPER_ADMIN);
        service = mock(SimpleAppFacilityRegistrationService.class);
        mvc = MockMvcBuilders.standaloneSetup(new SimpleAppFacilityRegistrationController(service, 200))
                .setControllerAdvice(new SimpleAppIntegrationExceptionHandler()).build();
    }

    @AfterEach
    void signOut() {
        SimpleAppOperatorUsers.signOut();
    }

    @Test
    void aNonSuperAdmin_isRefusedBeforeTheBodyIsRead() throws Exception {
        SimpleAppOperatorUsers.signIn(SimpleAppOperatorUsers.NURSE);

        mvc.perform(put(PATH).contentType(MediaType.APPLICATION_JSON).content(SimpleAppOperatorUsers.OVERSIZED_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    private static SimpleAppFacilityRegistrationResponse answer(String status, Boolean changed) {
        return new SimpleAppFacilityRegistrationResponse("888341", 200, "Dinajpur", "27", status, "CANDIDATE", "927002", false, "superuser",
                "r", "t", null, null, "wait", changed);
    }

    @Test
    void putRegistersTheFacility_andAnswers202() throws Exception {
        when(service.register(eq("888341"), any())).thenReturn(answer("SUCCESS", true));

        mvc.perform(put(PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.simpleapp_registration_status").value("SUCCESS"))
                .andExpect(jsonPath("$.simpleapp_facility_id").value("927002"))
                .andExpect(jsonPath("$.changed").value(true));
    }

    @Test
    void aRequestBodyOverTheLimitIsRefusedBeforeTheService() throws Exception {
        String large = "{\"reason\":\"" + "x".repeat(300) + "\"}";

        mvc.perform(put(PATH).contentType(MediaType.APPLICATION_JSON).content(large)).andExpect(status().isContentTooLarge());

        verify(service, never()).register(any(), any());
    }

    @Test
    void getAnswersTheStatus() throws Exception {
        when(service.get("888341")).thenReturn(answer("FAILURE", null));

        mvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simpleapp_registration_status").value("FAILURE"))
                .andExpect(jsonPath("$.changed").doesNotExist());
    }

    @Test
    void aRefusalHasTheSharedErrorShape() throws Exception {
        when(service.get("1")).thenThrow(new SimpleAppIntegrationException(HttpStatus.NOT_FOUND, SimpleAppIntegrationConstants.ERR_NOT_FOUND,
                "No health facility has the FHIR Organization id 1"));

        mvc.perform(get("/simpleapp-integration/facilities/1/simpleapp-registration"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(SimpleAppIntegrationConstants.ERR_NOT_FOUND));
    }
}

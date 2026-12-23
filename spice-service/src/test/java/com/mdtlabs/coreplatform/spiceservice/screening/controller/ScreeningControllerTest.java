package com.mdtlabs.coreplatform.spiceservice.screening.controller;

import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.screening.service.ScreeningService;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * ScreeningControllerTEST class used to test all possible positive
 * and negative cases for all methods and conditions used in ScreeningController class.
 * </p>
 *
 * @author Gokul created on Aug 27 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningControllerTest {
    @InjectMocks
    ScreeningController screeningController;

    @Mock
    ScreeningService screeningService;

    @Test
    void getCountOfUserTest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        //when
        when(screeningService.getPatientCountOfUsers(request)).thenReturn(new DashboardDetails());
        //then
        SuccessResponse<DashboardKpiDetails> response = screeningController.getCountOfUser(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void getCountOfUserReturnsTheEncounterAndDiagnosisCountsFromOneResponse() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        DashboardDetails details = new DashboardDetails();
        details.setRegistered(12);
        details.setMedicalReview(4);
        details.setHypertensionOnly(3L);
        details.setDiabetesOnly(2L);
        details.setHypertensionAndDiabetes(2L);
        when(screeningService.getPatientCountOfUsers(request)).thenReturn(details);

        SuccessResponse<DashboardKpiDetails> response = screeningController.getCountOfUser(request);

        SuccessMessage<?> body = (SuccessMessage<?>) response.getBody();
        DashboardDetails entity = (DashboardDetails) body.getEntity();
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        Assertions.assertEquals(12, entity.getRegistered());
        Assertions.assertEquals(4, entity.getMedicalReview());
        Assertions.assertEquals(3L, entity.getHypertensionOnly());
        Assertions.assertEquals(2L, entity.getDiabetesOnly());
        Assertions.assertEquals(2L, entity.getHypertensionAndDiabetes());
        Assertions.assertEquals(6005, SuccessCode.PATIENTS_COUNT_FETCHED.getKey());
    }

    @Test
    void getCountOfUserReturnsOnlyTheKpisWhenTheServiceDoes() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        DashboardKpiDetails kpisOnly = new DashboardKpiDetails(
                java.util.List.of(new DashboardKpiDTO("total_calls", "Total Calls", "মোট কল", "120")));
        when(screeningService.getPatientCountOfUsers(request)).thenReturn(kpisOnly);

        SuccessResponse<DashboardKpiDetails> response = screeningController.getCountOfUser(request);

        SuccessMessage<?> body = (SuccessMessage<?>) response.getBody();
        Assertions.assertSame(kpisOnly, body.getEntity());
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getRmnchServiceCountTest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        //when
        when(screeningService.getRmnchServiceCount(request)).thenReturn(new RmnchServiceCountDTO());
        //then
        SuccessResponse<RmnchServiceCountDTO> response = screeningController.getRmnchServiceCount(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPoDashboardCountTest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        PractitionerDashboardCountDTO counts = new PractitionerDashboardCountDTO();
        counts.setNcdReferred(4);
        //when
        when(screeningService.getPoDashboardCount(request)).thenReturn(counts);
        //then
        SuccessResponse<PractitionerDashboardCountDTO> response = screeningController.getPoDashboardCount(request);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        SuccessMessage<?> body = (SuccessMessage<?>) response.getBody();
        Assertions.assertNotNull(body);
        Assertions.assertSame(counts, body.getEntity());
        Assertions.assertEquals(6008, SuccessCode.PO_DASHBOARD_COUNT_FETCHED.getKey());
    }

    @Test
    void getFoDashboardCountTest() throws Exception {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        //when
        when(screeningService.getFoDashboardCount(request)).thenReturn(new PractitionerDashboardCountDTO());
        //then
        SuccessResponse<PractitionerDashboardCountDTO> response = screeningController.getFoDashboardCount(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(screeningService).getFoDashboardCount(request);
        verify(screeningService, never()).getPoDashboardCount(any());
    }

    @Test
    void foDashboardCountSuccessCodeIs6009() {
        Assertions.assertEquals(6009, SuccessCode.FO_DASHBOARD_COUNT_FETCHED.getKey());
    }
}

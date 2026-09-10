package com.mdtlabs.coreplatform.spiceservice.screening.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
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
        SuccessResponse<DashboardDetails> response = screeningController.getCountOfUser(request);
        Assertions.assertNotNull(response);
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
}

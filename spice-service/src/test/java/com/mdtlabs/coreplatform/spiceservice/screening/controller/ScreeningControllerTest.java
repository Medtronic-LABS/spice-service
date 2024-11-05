package com.mdtlabs.coreplatform.spiceservice.screening.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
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
    void createScreeningLogTest() throws Exception {
        //given
        ScreeningLogRequestDTO screeningLogRequestDTO = new ScreeningLogRequestDTO();
        boolean response;

        //when
        when(screeningService.processScreeningLog(screeningLogRequestDTO)).thenReturn(new BioDataDTO());

        //then
        response = screeningController.processScreeningLog(screeningLogRequestDTO).hasBody();
        Assertions.assertTrue(response);
    }
}

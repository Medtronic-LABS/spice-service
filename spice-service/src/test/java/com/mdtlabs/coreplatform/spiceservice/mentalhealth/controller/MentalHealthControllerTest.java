package com.mdtlabs.coreplatform.spiceservice.mentalhealth.controller;

import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MentalHealthDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MentalHealthControllerTest {
    @InjectMocks
    MentalHealthController mentalHealthController;
    @Mock
    MentalHealthService mentalHealthService;

    @Test
    void createMentalHealth() {
        AssessmentDTO request = TestDataProvider.getAssessmentData();
        doNothing().when(mentalHealthService).createMentalHealth(request);
        SuccessResponse<String> response = mentalHealthController.createMentalHealth(request);
        Assertions.assertEquals(HttpStatus.CREATED, response.getStatusCode());
        Assertions.assertNotNull(response);
    }

    @Test
    void getMentalHealthDetails() {
        RequestDTO request = TestDataProvider.getRequestDTO();
        MentalHealthDTO mentalHealthDTO = new MentalHealthDTO();
        //when
        when(mentalHealthService.getMentalHealthDetails(request)).thenReturn(mentalHealthDTO);
        SuccessResponse<MentalHealthDTO> response = mentalHealthController.getMentalHealthDetails(request);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        Assertions.assertNotNull(response);
    }

    @Test
    void createMentalHealthCondition() {
        AssessmentDTO request = TestDataProvider.getAssessmentData();
        doNothing().when(mentalHealthService).createMentalHealthCondition(request);
        SuccessResponse<String> response = mentalHealthController.createMentalHealthCondition(request);
        Assertions.assertEquals(HttpStatus.CREATED, response.getStatusCode());
        Assertions.assertNotNull(response);
    }

    @Test
    void getMentalHealthCondition() {
        AssessmentDTO request = TestDataProvider.getAssessmentData();
        when(mentalHealthService.getMentalHealthCondition(request)).thenReturn(null);
        SuccessResponse<AssessmentDTO> response = mentalHealthController.getMentalHealthCondition(request);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        Assertions.assertNotNull(response);
    }
}

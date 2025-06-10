package com.mdtlabs.coreplatform.spiceservice.mentalhealth.service;

import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MentalHealthDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.impl.MentalHealthServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MentalHealthServiceTest {

    @InjectMocks
    private MentalHealthServiceImpl mentalHealthService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Test
    void createMentalHealth() {
        //given
        TestDataProvider.init();
        AssessmentDTO mentalHealth = TestDataProvider.getAssessmentData();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createMentalHealth(TestConstants.BEARER_TEST, TestConstants.CLIENT, mentalHealth)).thenReturn(null);
        //then
        mentalHealthService.createMentalHealth(mentalHealth);
        TestDataProvider.cleanUp();
        Mockito.verify(fhirServiceApiInterface).createMentalHealth(TestConstants.BEARER_TEST, TestConstants.CLIENT, mentalHealth);
    }

    @Test
    void getMentalHealthDetails() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getMentalHealthDetails(TestConstants.BEARER_TEST, TestConstants.CLIENT, requestDTO)).thenReturn(new MentalHealthDTO());
        //then
        MentalHealthDTO response = mentalHealthService.getMentalHealthDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void createMentalHealthCondition() {
        //given
        TestDataProvider.init();
        AssessmentDTO mentalHealth = TestDataProvider.getAssessmentData();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createMentalHealthCondition(TestConstants.BEARER_TEST, TestConstants.CLIENT, mentalHealth)).thenReturn(null);
        //then
        mentalHealthService.createMentalHealthCondition(mentalHealth);
        TestDataProvider.cleanUp();
        Mockito.verify(fhirServiceApiInterface).createMentalHealthCondition(TestConstants.BEARER_TEST, TestConstants.CLIENT, mentalHealth);
    }

    @Test
    void getMentalHealthCondition() {
        //given
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getMentalHealthCondition(TestConstants.BEARER_TEST, TestConstants.CLIENT, assessmentDTO)).thenReturn(assessmentDTO);
        //then
        AssessmentDTO response = mentalHealthService.getMentalHealthCondition(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

}

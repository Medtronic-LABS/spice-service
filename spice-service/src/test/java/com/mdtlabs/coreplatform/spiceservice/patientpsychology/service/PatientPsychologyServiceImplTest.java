package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service;

import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PsychologyDTO;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.impl.PatientPsychologyServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientPsychologyServiceImplTest {
    @InjectMocks
    private PatientPsychologyServiceImpl patientPsychologyService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Test
    void removePsychologyDataById(){
        TestDataProvider.init();
        PsychologyDTO request = new PsychologyDTO();

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.removePsychologyData(TestConstants.BEARER_TEST, TestConstants.CLIENT, request)).thenReturn(request);

        PsychologyDTO response = patientPsychologyService.removePsychologyDataById(request);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void updatePsychologyData(){
        TestDataProvider.init();
        PsychologyDTO request = new PsychologyDTO();

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.updatePsychology(TestConstants.BEARER_TEST, TestConstants.CLIENT, request)).thenReturn(request);

        PsychologyDTO response = patientPsychologyService.updatePsychologyData(request);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void savePsychologyData() {
        TestDataProvider.init();
        PsychologyDTO request = new PsychologyDTO();

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.savePatientPsychology(TestConstants.BEARER_TEST, TestConstants.CLIENT, request)).thenReturn(request);

        PsychologyDTO response = patientPsychologyService.savePsychologyData(request);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void getPsychologyDataByUserIdAndRelatedPersonId() {
        TestDataProvider.init();
        PsychologyDTO request = new PsychologyDTO();
        
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPatientPsychology(TestConstants.BEARER_TEST, TestConstants.CLIENT, request)).thenReturn(List.of(request));

        List<PsychologyDTO> response = patientPsychologyService.getPsychologyDataByUserIdAndRelatedPersonId(request);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }
}

package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service;

import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.repository.PatientPsychologyRepository;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.impl.PatientPsychologyServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientPsychologyServiceImplTest {
	
	@InjectMocks
    private PatientPsychologyServiceImpl patientPsychologyService;
    @Mock
    private PatientPsychologyRepository patientPsychologyRepository;

    @Mock
    private UserApiInterface userApiInterface;

    @Test
    @DisplayName("AddPatientPsychologyWithInvalidId Test")
    void addPatientPsychologyWithInvalidId() {
        //given
        PatientPsychologyRequestDTO requestDTO = new PatientPsychologyRequestDTO();
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.addPatientPsychology(requestDTO));
    }

    @Test
    @DisplayName("AddPatientPsychologyWithValidData Test")
    void addPatientPsychologyWithValidData() {
        //given
    	PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
        List<PatientPsychology> patientPsychology = List.of(TestDataProvider.getPatientPsychology());
        requestDTO.setCounselor(Constants.BOOLEAN_FALSE);
        TestDataProvider.init();
        //when
        TestDataProvider.getStaticMock();
        when(patientPsychologyRepository.saveAll(patientPsychology)).thenReturn(patientPsychology);
        //then
        List<PatientPsychology> actualResult = patientPsychologyService
                .addPatientPsychology(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientPsychology, actualResult);
        Assertions.assertEquals(patientPsychology.get(0).getPatientTrackId(), actualResult.get(0).getPatientTrackId());
    }

}

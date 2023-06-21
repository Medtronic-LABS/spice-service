package com.mdtlabs.coreplatform.spiceservice.patientpsychology.controller;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.PatientPsychologyService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 *  PatientPsychologyControllerTest class used to test all possible positive
 *  and negative cases for all methods and conditions used in PatientPsychologyController class.
 * </p>
 *
 * @author Jeyaharini T A created on June 16, 2023
 */
@ExtendWith(MockitoExtension.class)
class PatientPsychologyControllerTest {
	
	@InjectMocks
    private PatientPsychologyController patientPsychologyController;
    @Mock
    private PatientPsychologyService patientPsychologyService;
    //given
    private PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
    private PatientPsychology patientPsychology = TestDataProvider.getPatientPsychology();
    private List<PatientPsychology> patientPsychologyList = List.of(patientPsychology);
    private List<PatientPsychologyResponseDTO> responseDTOList = List.of(TestDataProvider
            .getPatientPsychologyResponseDTO());
    private SuccessResponse<List<PatientPsychology>> listSuccessResponse;

    @Test
    @DisplayName("AddPatientPsychology Test")
    void addPatientPsychology() {
        //when
        when(patientPsychologyService.addPatientPsychology(requestDTO)).thenReturn(patientPsychologyList);
        //then
        listSuccessResponse = patientPsychologyController.addPatientPsychology(requestDTO);
        Assertions.assertEquals(HttpStatus.CREATED, listSuccessResponse.getStatusCode());
        Assertions.assertNotNull(patientPsychology);
        Assertions.assertEquals(requestDTO.getPatientTrackId(),
        		patientPsychologyService.addPatientPsychology(requestDTO).get(0).getPatientTrackId());
        Assertions.assertEquals(requestDTO.getClinicianNotes().size(),
        		patientPsychologyService.addPatientPsychology(requestDTO).size());

    }

    @Test
    @DisplayName("GetPatientPsychology Test")
    void getPatientPsychology() {
        //when
        when(patientPsychologyService.getPatientPsychologyList(requestDTO)).thenReturn(responseDTOList);
        //then
        SuccessResponse<List<PatientPsychologyResponseDTO>> listSuccessResponse = patientPsychologyController.getPatientPsychologyList(requestDTO);
        Assertions.assertEquals(HttpStatus.OK, listSuccessResponse.getStatusCode());
        Assertions.assertEquals(requestDTO.getId(),
        		patientPsychologyService.getPatientPsychologyList(requestDTO).get(0).getId());
        Assertions.assertEquals(responseDTOList.get(0).getCounselorAssessment(),
        		patientPsychologyService.getPatientPsychologyList(requestDTO).get(0).getCounselorAssessment());
    }

    @Test
    @DisplayName("UpdatePatientPsychology Test")
    void updatePatientPsychology() {
        //when
        when(patientPsychologyService.updatePatientPsychology(requestDTO)).thenReturn(patientPsychologyList);
        //then
        listSuccessResponse = patientPsychologyController.updatePatientPsychology(requestDTO);
        Assertions.assertEquals(HttpStatus.OK, listSuccessResponse.getStatusCode());
        Assertions.assertEquals(patientPsychologyList.get(0).getCounselorAssessment(),
        		patientPsychologyService.updatePatientPsychology(requestDTO).get(0).getCounselorAssessment());
        Assertions.assertNotEquals(patientPsychologyList,
        		patientPsychologyService.updatePatientPsychology(new PatientPsychologyRequestDTO()));
    }
    
    @Test
    @DisplayName("RemovePatientPsychology Test")
    void removePatientPsychology() {
        //given
        PatientPsychologyRequestDTO patientPsychologyRequestDTO =  TestDataProvider.getPatientPsychologyRequestDto();
        patientPsychologyController.removePatientPsychology(patientPsychologyRequestDTO);
        ModelMapper modelMapper = new ModelMapper();
        verify(patientPsychologyService, atLeastOnce()).removePatientPsychology(modelMapper.map(patientPsychologyRequestDTO, PatientPsychology.class)); 
    }

}

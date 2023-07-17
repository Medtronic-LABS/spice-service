package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.repository.PatientTrackerRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ReviewerDetailsDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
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
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Mock
    private UserApiInterface userApiInterface;

    @Mock
    private PatientTrackerService patientTrackerService;

    @Mock
    private PatientTrackerRepository patientTrackerRepository;

    private PatientPsychology patientPsychology;
    
    @ParameterizedTest
    @DisplayName("AddPatientPsychologyWithInvalidIds Test")
    @CsvSource({",", ",0", "0,", "0,0", "1,-1", "-1,1"})
    void addPatientPsychologyWithInvalidIds(Long patientTrackId, Long patientVisitId) {
        //given
        PatientPsychologyRequestDTO requestDTO = new PatientPsychologyRequestDTO();
        requestDTO.setPatientTrackId(patientTrackId);
        requestDTO.setPatientVisitId(patientVisitId);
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
        PatientTracker expectedPatientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();
        //when
        TestDataProvider.getStaticMock();
        when(patientPsychologyRepository.saveAll(patientPsychology)).thenReturn(patientPsychology);
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(expectedPatientTracker);
        //then
        List<PatientPsychology> actualResult = patientPsychologyService
                .addPatientPsychology(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientPsychology, actualResult);
        Assertions.assertEquals(patientPsychology.get(0).getPatientTrackId(), actualResult.get(0).getPatientTrackId());
    }
    
    @Test
    @DisplayName("AddPatientPsychologyWithNullClinicianNotes Test")
    void addPatientPsychologyWithNullClinicianNote() {
        //given
    	PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
        List patientPsychology = new ArrayList<>();
        requestDTO.setCounselor(Constants.BOOLEAN_FALSE);
        requestDTO.setClinicianNotes(null);
        PatientTracker expectedPatientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        //when
        when(patientPsychologyRepository.saveAll(patientPsychology)).thenReturn(patientPsychology);
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(expectedPatientTracker);
        //then
        List actualResult = patientPsychologyService
                .addPatientPsychology(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientPsychology, actualResult);
        Assertions.assertTrue(actualResult.isEmpty());
    }

//    @Test
    @DisplayName("AddPatientPsychology Test")
    void addPatientPsychology() {
        //given
    	PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
    	List<PatientPsychology> patientPsychologyList = List.of(TestDataProvider.getPatientPsychology());
    	patientPsychologyList.get(0).setAssessedBy(1l);
        requestDTO.setCounselor(Constants.BOOLEAN_TRUE);
        patientPsychologyList.get(0).setCounselorAssessment(Constants.ASSESSMENT);
        TestDataProvider.init();
      
        //when
        TestDataProvider.getStaticMock();
        
        when(patientPsychologyRepository.saveAll(patientPsychologyList)).thenReturn(patientPsychologyList);
        //then
        List<PatientPsychology> actualResult = patientPsychologyService.addPatientPsychology(requestDTO);
       
        Assertions.assertTrue(requestDTO.isCounselor());
        Assertions.assertEquals(patientPsychologyList, actualResult);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientPsychologyList.get(0).getPatientTrackId(), actualResult.get(0).getPatientTrackId());

    }

    @Test
    @DisplayName("GetPatientPsychologyWithInvalidId Test")
    void getNutritionLifestyleListWithInvalidId() {
        //given
    	PatientPsychologyRequestDTO requestDTO = new PatientPsychologyRequestDTO();
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.getPatientPsychologyList(requestDTO));
    }
    
    @ParameterizedTest
    @DisplayName("GetPatientPsychologyWithInvalidIds Test")
    @CsvSource({",", ",0", "0,", "0,0", "-1,-1", "1,-1", "-1,1"})
    void GetPatientPsychologyWithInvalidIda(Long patientTrackId, Long tenantId) {
        //given
        PatientPsychologyRequestDTO requestDTO = new PatientPsychologyRequestDTO();
        requestDTO.setPatientTrackId(patientTrackId);
        requestDTO.setTenantId(tenantId);
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.getPatientPsychologyList(requestDTO));
    }

    @Test
    @DisplayName("GetPatientPsychologyWithTrackId Test")
    void getPatientPsychologyWithTrackId() {
        //given
        PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
        requestDTO.setCounselor(Constants.BOOLEAN_TRUE);
        requestDTO.setCounselorHistoryRequired(Constants.BOOLEAN_TRUE);
        requestDTO.setPatientTrackId(1l);
        patientPsychology = TestDataProvider.getPatientPsychology();
        patientPsychology.setReferredBy(1l);
        List<PatientPsychology> patientPsychologies = List.of(patientPsychology);
        PatientPsychologyResponseDTO psychologyResponseDTO = TestDataProvider.getPatientPsychologyResponseDTO();
        psychologyResponseDTO.setId(1l);
        psychologyResponseDTO.setClinicianNote("Diabetes Education");
        psychologyResponseDTO.setCounselorAssessment(Constants.ASSESSMENT);
        ReviewerDetailsDTO referredByDetails = TestDataProvider.getReviewerDetailsDto();
        referredByDetails.setFirstName("first_name");
        referredByDetails.setUserName(null);
        psychologyResponseDTO.setReferredBy(referredByDetails);
        psychologyResponseDTO.setCounselorAssessment(null);
        
        List<PatientPsychologyResponseDTO> responseDTOS = List.of(psychologyResponseDTO);
        TestDataProvider.init();
        Map<Long, UserDTO> userMap = new HashMap<>();
        userMap.put(1l, TestDataProvider.getUserDTO());
        ResponseEntity<Map<Long, UserDTO>> mapResponse = new ResponseEntity<>(userMap, HttpStatus.OK);
        //when
        when(patientPsychologyRepository.getPatientPsychologyList(requestDTO.getPatientTrackId(),
                requestDTO.getTenantId(), Constants.BOOLEAN_TRUE,null,
                 null)).thenReturn(patientPsychologies);
        TestDataProvider.getStaticMock();
        when(userApiInterface.getUsers(CommonUtil.getAuthToken(),
                1L, Set.of(1L))).thenReturn(mapResponse);
        //then
        List<PatientPsychologyResponseDTO> actualResponse = patientPsychologyService.getPatientPsychologyList(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTOS, actualResponse);
    }

    @Test
    @DisplayName("UpdatePatientPsychologyWithNull Test")
    void updatePatientPsychologyWithNull() {
        //
        PatientPsychologyRequestDTO requestDTO = null;
        //when
        Assertions.assertThrows(SpiceValidation.class,
                ()->patientPsychologyService.updatePatientPsychology(requestDTO));
    }

    @ParameterizedTest
    @DisplayName("UpdatePatientPsychologyWithInvalidPatientId Test")
    @CsvSource({", ", "1,", ",1",})
    void updatePatientPsychologyWithInvalidPatientId(Long patientTrackId, Long patientVisitId) {
        //given
        PatientPsychologyRequestDTO requestDTO = new PatientPsychologyRequestDTO();
        requestDTO.setPatientTrackId(patientTrackId);
        requestDTO.setPatientVisitId(patientVisitId);

        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.updatePatientPsychology(requestDTO));
    }

    @Test
    @DisplayName("UpdatePatientPsychologyWithLifestyleAssessmentNull Test")
    void updatePatientPsychologyWithAssessmentNull() {
        //given
    	PatientPsychologyRequestDTO requestDTO = new PatientPsychologyRequestDTO();
        requestDTO.setPatientVisitId(null);
        requestDTO.setPatientTrackId(null);
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientPsychologyService.updatePatientPsychology(requestDTO));
    }

    @Test
    @DisplayName("UpdatePatientPsychology Test")
    void updatePatientPsychology() {
        //given
        patientPsychology = TestDataProvider.getPatientPsychology();
        PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
        requestDTO.setCounselorAssessment(Constants.ASSESSMENT);
        patientPsychology.setCounselorAssessment(Constants.ASSESSMENT);
        List<PatientPsychology> patientPsychologies = List.of(patientPsychology);
        List<Long> ids = List.of(1l);
        PatientTracker expectedPatientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();
        //when
        when(patientPsychologyRepository.getPatientPsychologyByIds(ids,
                requestDTO.getPatientTrackId())).thenReturn(patientPsychologies);
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(expectedPatientTracker);
        when(patientPsychologyRepository.getPatientPsychologyUnreviewedCount(requestDTO.getPatientTrackId())).thenReturn(TestConstants.ZERO);
        when(patientPsychologyRepository.saveAll(patientPsychologies)).thenReturn(patientPsychologies);
        //then
        List<PatientPsychology> actualList = patientPsychologyService
                .updatePatientPsychology(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientPsychologies, actualList);
    }

    @Test
    @DisplayName("updatePartialPatientPsychology Test")
    void updatePartialPatientPsychology() {
        //given
        patientPsychology = TestDataProvider.getPatientPsychology();
        PatientPsychologyRequestDTO requestDTO = TestDataProvider.getPatientPsychologyRequestDto();
        requestDTO.setCounselorAssessment(Constants.ASSESSMENT);
        patientPsychology.setCounselorAssessment(Constants.ASSESSMENT);
        List<PatientPsychology> patientPsychologies = List.of(patientPsychology);
        List<Long> ids = List.of(1l);
        PatientTracker expectedPatientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();
        //when
        when(patientPsychologyRepository.getPatientPsychologyByIds(ids,
                requestDTO.getPatientTrackId())).thenReturn(patientPsychologies);
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(expectedPatientTracker);
        when(patientPsychologyRepository.getPatientPsychologyReviewedCount(requestDTO.getPatientTrackId())).thenReturn(TestConstants.INTEGER_ONE);
        when(patientPsychologyRepository.saveAll(patientPsychologies)).thenReturn(patientPsychologies);
        //then
        List<PatientPsychology> actualList = patientPsychologyService
                .updatePatientPsychology(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientPsychologies, actualList);
    }
    
    @Test
    @DisplayName("RemovePatientPsychologyWithInvalidId Test")
    void removePatientPsychologyWithInvalidId() {
        //given
        patientPsychology = new PatientPsychology();
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.removePatientPsychology(patientPsychology));
    }

    @ParameterizedTest
    @DisplayName("RemovePatientWithInvalidPsychologyId Test")
    @CsvSource({"0", "-1"})
    void removePatientWithInvalidPsychologyId(Long id) {
        //given
        patientPsychology = new PatientPsychology();
        patientPsychology.setId(id);

        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.removePatientPsychology(patientPsychology));
    }
    
    @ParameterizedTest
    @DisplayName("RemovePatientWithInvalidVisitId Test")
    @CsvSource({"0", "-1"})
    void removePatientWithInvalidVisitId(Long id) {
        //given
        patientPsychology = new PatientPsychology();
        patientPsychology.setId(1L);
        patientPsychology.setPatientVisitId(id);

        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                ()->patientPsychologyService.removePatientPsychology(patientPsychology));
    }

    @Test
    @DisplayName("RemovePatientPsychology Test")
    void removePatientPsychology() {
        //given
        patientPsychology = TestDataProvider.getPatientPsychology();
        patientPsychology.setDeleted(true);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Date nextMedicalReviewDate = new Date();
    
        //when
        when(patientPsychologyRepository.findById(1L)).thenReturn(Optional.ofNullable(patientPsychology));
        when(patientTrackerService.getPatientTrackerById(1L)).thenReturn(patientTracker);
        when(patientTreatmentPlanService.getNextFollowUpDate(1L, Constants.FREQUENCY_MEDICAL_REVIEW))
                .thenReturn(nextMedicalReviewDate);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
    
        //then
        patientPsychologyService.removePatientPsychology(patientPsychology);
        verify(patientPsychologyRepository, atLeastOnce()).save(patientPsychology); 
    }

    @Test
    void getPsychologyReviewedCount() {
        //when
        when(patientPsychologyRepository.getPsychologyReviewedCount(TestConstants.ONE)).thenReturn(Constants.ONE);

        //then
        int response = patientPsychologyService.getPsychologyReviewedCount(TestConstants.ONE);
        Assertions.assertEquals(Constants.ONE, response);
    }
}

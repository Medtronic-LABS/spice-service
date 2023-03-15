package com.mdtlabs.coreplatform.spiceservice.medicalreview.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.spice.ContinuousMedicalReviewDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RedRiskDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientComorbidity;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientComplication;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientCurrentMedication;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientDiagnosis;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalReview;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTreatmentPlan;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientVisit;
import com.mdtlabs.coreplatform.spiceservice.common.RedRiskService;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.PatientMedicalReviewMapper;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientComorbidityRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientComplicationRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientCurrentMedicationRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientDiagnosisRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientLifestyleRepository;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.repository.MedicalReviewRepository;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.impl.MedicalReviewServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.patientlabtest.service.PatientLabTestService;
import com.mdtlabs.coreplatform.spiceservice.patientnutritionlifestyle.service.PatientNutritionLifestyleService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.spiceservice.patientvisit.service.PatientVisitService;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 *     MedicalReviewServiceImplTest class used to test all possible positive
 *     and negative cases for all methods and conditions used in MedicalReviewServiceImpl class.
 * </p>
 *
 * @author Jaganathan created on Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MedicalReviewServiceImplTest {

    @InjectMocks
    private MedicalReviewServiceImpl medicalReviewService;
    @Mock
    private MedicalReviewRepository medicalReviewRepository;
    @Mock
    private PatientTrackerService patientTrackerService;
    @Mock
    private PrescriptionService prescriptionService;
    @Mock
    private PatientLabTestService patientLabTestService;
    @Mock
    private PatientNutritionLifestyleService nutritionLifestyleService;
    @Mock
    private RedRiskService redRiskService;
    @Mock
    private PatientComorbidityRepository comorbidityRepository;
    @Mock
    private PatientMedicalReviewMapper medicalReviewMapper;
    @Mock
    private PatientCurrentMedicationRepository medicationRepository;
    @Mock
    private PatientComplicationRepository complicationRepository;
    @Mock
    private PatientDiagnosisRepository diagnosisRepository;
    @Mock
    private PatientLifestyleRepository lifestyleRepository;
    @Mock
    private PatientVisitService patientVisitService;
    @Mock
    private PatientTreatmentPlanService treatmentPlanService;

    @Test
    @DisplayName("AddMedicalReviewWithNullCheck Test")
    void addMedicalReviewWithNullCheck() {
        MedicalReviewDTO medicalReviewDTO = new MedicalReviewDTO();
        Assertions.assertThrows(BadRequestException.class,
                () -> medicalReviewService.addMedicalReview(medicalReviewDTO));
    }

    @Test
    @DisplayName("AddMedicalReviewWithNullCheck Test")
    void addMedicalReviewWithNullContinuousMedicalReview() {
        MedicalReviewDTO medicalReviewDTO = new MedicalReviewDTO();
        medicalReviewDTO.setPatientTrackId(1l);
        Assertions.assertThrows(BadRequestException.class,
                () -> medicalReviewService.addMedicalReview(medicalReviewDTO));
    }

    @Test
    @DisplayName("AddMedicalReviewWithInvalidData Test")
    void addMedicalReviewWithInvalidData() {
        MedicalReviewDTO medicalReviewDTO = new MedicalReviewDTO();
        medicalReviewDTO.setPatientTrackId(1l);
        medicalReviewDTO.setContinuousMedicalReview(new ContinuousMedicalReviewDTO());
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        //when
        when(patientTrackerService.getPatientTrackerById(medicalReviewDTO.getPatientTrackId()))
                .thenReturn(patientTracker);
        //then
        Assertions.assertNotNull(patientTracker);
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> medicalReviewService.addMedicalReview(medicalReviewDTO));
    }

    @Test
    @DisplayName("AddMedicalReviewWithValidData Test")
    void addMedicalReviewWithValidData() {
        MedicalReviewDTO medicalReviewDTO = new MedicalReviewDTO();
        medicalReviewDTO.setPatientTrackId(1l);
        medicalReviewDTO.setContinuousMedicalReview(new ContinuousMedicalReviewDTO());
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        //when
        when(patientTrackerService.getPatientTrackerById(medicalReviewDTO.getPatientTrackId()))
                .thenReturn(patientTracker);
        //then
        Assertions.assertNotNull(patientTracker);
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> medicalReviewService.addMedicalReview(medicalReviewDTO));
    }

    @Test
    @DisplayName("AddMedicalReviewWithNull Test")
    void addMedicalReviewWithNull() {
        //given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        MedicalReviewDTO medicalReviewDTO = TestDataProvider.getMedicalReviewDTO();
        medicalReviewDTO.setInitialMedicalReview(TestDataProvider.getInitialMedicalReviewDTO());
        medicalReviewDTO.setContinuousMedicalReview(new ContinuousMedicalReviewDTO());
        PatientMedicalReview medicalReview = TestDataProvider.getPatientMedicalReview();
        PatientDiagnosis patientDiagnosis = TestDataProvider.getPatientDiagnosis();
        Set<PatientCurrentMedication> currentMedications = Set.of(TestDataProvider.getPatientCurrentMedication());
        List<PatientCurrentMedication> currentMedicationList = List.of(TestDataProvider.getPatientCurrentMedication());
        PatientComorbidity comorbidity = TestDataProvider.getPatientComorbidity();
        Set<PatientComorbidity> comorbidities = Set.of(comorbidity);
        List<PatientComorbidity> comorbidityList = List.of(comorbidity);
        PatientComplication patientComplication = TestDataProvider.getPatientComplication();
        Set<PatientComplication> complications = Set.of(patientComplication);
        List<PatientComplication> complicationList = List.of(patientComplication);
        Set<PatientLifestyle> lifestyles = Set.of(TestDataProvider.getPatientLifestyle());
        List<PatientLifestyle> lifestyleList = List.of(TestDataProvider.getPatientLifestyle());
        PatientVisit patientVisit = TestDataProvider.getPatientVisit();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        //when
        when(patientTrackerService.getPatientTrackerById(medicalReviewDTO.getPatientTrackId()))
                .thenReturn(patientTracker);
        when(redRiskService.getPatientRiskLevel(patientTracker, patientDiagnosis, new RedRiskDTO(12,
                "", ""))).thenReturn("");
        when(medicationRepository.saveAll(currentMedications)).thenReturn(currentMedicationList);
        when(comorbidityRepository.saveAll(comorbidities)).thenReturn(comorbidityList);
        when(complicationRepository.saveAll(complications)).thenReturn(complicationList);
        when(diagnosisRepository.save(patientDiagnosis)).thenReturn(patientDiagnosis);
        when(lifestyleRepository.saveAll(lifestyles)).thenReturn(lifestyleList);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(medicalReviewMapper.setMedicalReviewDto(medicalReviewDTO)).thenReturn(medicalReview);
        when(medicalReviewRepository.save(medicalReview)).thenReturn(medicalReview);
        when(patientVisitService.getPatientVisit(medicalReviewDTO.getPatientVisitId(),
                medicalReviewDTO.getTenantId())).thenReturn(patientVisit);
        when(patientVisitService.updatePatientVisit(patientVisit)).thenReturn(patientVisit);
        when(treatmentPlanService.getPatientTreatmentPlan(patientTracker.getId())).thenReturn(treatmentPlan);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        //then
        medicalReviewService.addMedicalReview(medicalReviewDTO);
        verify(patientTrackerService, atLeastOnce()).addOrUpdatePatientTracker(patientTracker);
    }

    @Test
    @DisplayName("NullCheckWithTrackerIdNull Test")
    void NullCheckWithTrackIdNull() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> medicalReviewService.getMedicalReviewHistory(requestDTO));
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> medicalReviewService.getMedicalReviewSummaryHistory(requestDTO));
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> medicalReviewService.getPrescriptionAndLabtestCount(requestDTO));
    }

    @Test
    @DisplayName("GetPrescriptionAndLabTestCount Test")
    void getPrescriptionAndLabTestCountTest() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        Map<String, Integer> response = Map.of("nutritionLifestyleReviewedCount", 10 , "nonReviewedTestCount", 10, "prescriptionDaysCompletedCount", 0);
        Date endDate = new Date(12/12/12);
        Long patientTrackId = 1l;
        int count = 10;

        //when
        when(prescriptionService.getPrecriptionCount(endDate, patientTrackId)).thenReturn(count);
        when(patientLabTestService.getLabtestCount(patientTrackId)).thenReturn(count);
        when(nutritionLifestyleService.getNutritionLifestyleReviewedCount(patientTrackId)).thenReturn(count);
        //then
        Map<String, Integer> actualResponse = medicalReviewService.getPrescriptionAndLabtestCount(requestDTO);
        Assertions.assertEquals(response, actualResponse);
    }

    @Test
    @DisplayName("GetMedicalReviewSummaryHistoryWithInvalidVisitId Test")
    void getMedicalReviewSummaryHistoryWithInvalidVisitId() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setPatientTrackId(null);
        List<Map<String, Object>> patientVisits = new ArrayList<>();
        PatientVisit latestPatientVisit = null;
        MedicalReviewResponseDTO medicalReviewResponse = new MedicalReviewResponseDTO();
        medicalReviewResponse.setMedicalReviews(new ArrayList<>());
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> medicalReviewService.getMedicalReviewSummaryHistory(requestDTO));
    }

    //@Test
    @DisplayName("GetMedicalReviewSummaryHistory Test")
    void getMedicalReviewSummaryHistory() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        MedicalReviewResponseDTO responseDTO = TestDataProvider.getMedicalResponseDto();
        PatientVisit patientVisit = TestDataProvider.getPatientVisit();
        //when
        when(patientVisitService.getPatientVisitById(requestDTO.getPatientVisitId())).thenReturn(patientVisit);
        //then
        responseDTO = medicalReviewService.getMedicalReviewSummaryHistory(requestDTO);

    }
}

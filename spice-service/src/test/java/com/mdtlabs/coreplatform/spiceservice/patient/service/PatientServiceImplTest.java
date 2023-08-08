package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import javax.sql.DataSource;

import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.DiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.GetRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.LifestyleDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientGetRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientTrackerDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserListDTO;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.Organization;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.Lifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalReview;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTransfer;
import com.mdtlabs.coreplatform.common.model.entity.spice.ScreeningLog;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.ConversionUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.PatientMapper;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.repository.MedicalReviewRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.LifestyleService;
import com.mdtlabs.coreplatform.spiceservice.patienttransfer.repository.PatientTransferRepository;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.internal.InheritingConfiguration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;

import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.CommonRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.DiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.GetRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.LifestyleDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientDetailDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientGetRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientTrackerDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ResponseListDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserListDTO;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.County;
import com.mdtlabs.coreplatform.common.model.entity.Organization;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.Subcounty;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.CustomizedModule;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.Lifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.Patient;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientComorbidity;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientComplication;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientCurrentMedication;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientDiagnosis;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLabTest;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLabTestResult;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalCompliance;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalReview;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientNutritionLifestyle;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTransfer;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTreatmentPlan;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientVisit;
import com.mdtlabs.coreplatform.common.model.entity.spice.Prescription;
import com.mdtlabs.coreplatform.common.model.entity.spice.PrescriptionHistory;
import com.mdtlabs.coreplatform.common.model.entity.spice.RedRiskNotification;
import com.mdtlabs.coreplatform.common.model.entity.spice.ScreeningLog;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.ConversionUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.bplog.repository.BpLogRepository;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.PatientMapper;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientComorbidityRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientComplicationRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientCurrentMedicationRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientDiagnosisRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientLifestyleRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.repository.CustomizedModuleRepository;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.repository.GlucoseLogRepository;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.repository.MedicalReviewRepository;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.repository.MentalHealthRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.LifestyleService;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientPregnancyDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.impl.PatientServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.patientlabtest.repository.PatientLabTestRepository;
import com.mdtlabs.coreplatform.spiceservice.patientlabtest.repository.PatientLabTestResultRepository;
import com.mdtlabs.coreplatform.spiceservice.patientmedicalcompliance.repository.PatientMedicalComplianceRepository;
import com.mdtlabs.coreplatform.spiceservice.patientnutritionlifestyle.repository.PatientNutritionLifestyleRepository;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.repository.PatientPsychologyRepository;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.repository.PatientSymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.repository.PatientTrackerRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttransfer.repository.PatientTransferRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.repository.PatientTreatmentPlanRepository;
import com.mdtlabs.coreplatform.spiceservice.patientvisit.repository.PatientVisitRepository;
import com.mdtlabs.coreplatform.spiceservice.prescription.repository.PrescriptionHistoryRepository;
import com.mdtlabs.coreplatform.spiceservice.prescription.repository.PrescriptionRepository;
import com.mdtlabs.coreplatform.spiceservice.screeninglog.service.ScreeningLogService;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 * PatientServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in PatientServiceImpl class.
 * </p>
 *
 * @author Jaganathan created on Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceImplTest {

    @InjectMocks
    private PatientServiceImpl patientService;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private PatientTrackerService patientTrackerService;
    @Mock
    private BpLogRepository bpLogRepository;
    @Mock
    private BpLogService bpLogService;
    @Mock
    private GlucoseLogRepository glucoseLogRepository;
    @Mock
    private GlucoseLogService glucoseLogService;
    @Mock
    private ScreeningLogService screeningLogService;
    @Mock
    private RedRiskNotificationRepository redRiskNotificationRepository;
    @Mock
    private CustomizedModuleRepository customizedModuleRepository;
    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private PrescriptionHistoryRepository prescriptionHistoryRepository;
    @Mock
    private PatientLabTestRepository labTestRepository;
    @Mock
    private PatientLabTestResultRepository labTestResultRepository;
    @Mock
    private PatientLifestyleRepository patientLifestyleRepository;
    @Mock
    private LifestyleService lifestyleService;
    @Mock
    private PatientNutritionLifestyleRepository nutritionLifestyleRepository;
    @Mock
    private MentalHealthRepository mentalHealthRepository;
    @Mock
    private MedicalReviewRepository medicalReviewRepository;
    @Mock
    private PatientTransferRepository patientTransferRepository;
    @Mock
    private PatientAssessmentRepository patientAssessmentRepository;
    @Mock
    private PatientVisitRepository patientVisitRepository;
    @Mock
    private PatientComorbidityRepository comorbidityRepository;
    @Mock
    private PatientComplicationRepository complicationRepository;
    @Mock
    private PatientCurrentMedicationRepository medicationRepository;
    @Mock
    private PatientDiagnosisRepository diagnosisRepository;
    @Mock
    private PatientMedicalComplianceRepository medicalComplianceRepository;
    @Mock
    private PatientPregnancyDetailsRepository pregnancyDetailsRepository;
    @Mock
    private PatientSymptomRepository symptomRepository;
    @Mock
    private PatientTreatmentPlanRepository treatmentPlanRepository;
    @Mock
    private PatientMapper patientMapper;
    @Mock
    private AdminApiInterface adminApiInterface;
    @Mock
    private UserApiInterface userApiInterface;
    @Mock
    private DataSource dataSource;
    @Mock
    private ModelMapper mapper;
    @Mock
    private PatientPsychologyRepository patientPsychologyRepository;
    @Mock
    private PatientTrackerRepository patientTrackerRepository;

    private Country setUpPatientCountryDependencies(Patient patient) {
        // given
        Country country = TestDataProvider.getCountry();
        patient.setCountryId(country.getId());

        // when
        when(adminApiInterface.getCountryById(anyString(), anyLong(), anyLong())).thenReturn(country);
        return country;
    }

    private County setUpPatientCountyDependencies(Patient patient) {
        // given
        County county = TestDataProvider.getCounty();
        patient.setCountyId(county.getId());

        // when
        when(adminApiInterface.getCountyById(anyString(), anyLong(), anyLong())).thenReturn(county);
        return county;
    }

    private Subcounty setUpPatientSubCountyDependencies(Patient patient) {
        // given
        Subcounty subcounty = TestDataProvider.getSubCounty();
        subcounty.setId(1L);
        patient.setSubCountyId(subcounty.getId());

        // when
        when(adminApiInterface.getSubCountyById(anyString(), anyLong(), anyLong())).thenReturn(subcounty);
        return subcounty;
    }

    @Test
    @DisplayName("GetPatientBasicDetailsWithIdNUll Test")
    void getPatientBasicDetailsWithTrackIdNull() {
        //given
        CommonRequestDTO requestDTO = new CommonRequestDTO();

        //then
        Assertions.assertNull(requestDTO.getPatientTrackId());
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientService.getPatientBasicDetails(requestDTO));
    }

    @Test
    @DisplayName("GetPatientBasicDetailsWithValidId")
    void getPatientBasicDetailsWithValidId() {
        //given
        CommonRequestDTO requestDTO = TestDataProvider.getCommonRequestDTO();
        Patient patient = TestDataProvider.getPatient();
        Date today = new Date();
        PatientDetailDTO patientDetailDTO = TestDataProvider.getPatientDetailsDTO();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setNextMedicalReviewDate(today);
        PatientDetailDTO detailsDTO = new PatientDetailDTO();
        //when
        when(patientRepository.findByIdAndIsDeleted(requestDTO.getId(),
                Constants.BOOLEAN_FALSE)).thenReturn(patient);
        
        doNothing().when(mapper).map(patient, detailsDTO);
        when(patientTrackerRepository.findByPatientId(requestDTO.getId())).thenReturn(patientTracker);
        patientDetailDTO.setNextMedicalReviewDate(today);
        //then
        PatientDetailDTO actualDetails = patientService.getPatientBasicDetails(requestDTO);
        assertNotNull(actualDetails);
    }
    
    @Test
    @DisplayName("ListMyPatients Test")
    void listMyPatients() {
        //given
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        ResponseListDTO responseListDTO = new ResponseListDTO();
        //when
        when(patientTrackerService.listMyPatients(requestDTO)).thenReturn(responseListDTO);
        //then
        ResponseListDTO actualResponse = patientService.listMyPatients(requestDTO);
        Assertions.assertEquals(responseListDTO, actualResponse);

        //given
        requestDTO = TestDataProvider.getPatientRequestDTO();
        responseListDTO = TestDataProvider.getResponseListDTO();
        //when
        when(patientTrackerService.listMyPatients(requestDTO)).thenReturn(responseListDTO);
        //then
        actualResponse = patientService.listMyPatients(requestDTO);
        Assertions.assertEquals(responseListDTO, actualResponse);
        Assertions.assertEquals(responseListDTO.getTotalCount(), actualResponse.getTotalCount());
    }

    @Test
    @DisplayName("SearchPatients Test")
    void searchPatients() {
        //given
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        ResponseListDTO responseListDTO = new ResponseListDTO();
        //when
        when(patientTrackerService.searchPatients(requestDTO)).thenReturn(responseListDTO);
        //then
        ResponseListDTO actualResponse = patientService.searchPatients(requestDTO);
        Assertions.assertEquals(responseListDTO, actualResponse);

        //given
        requestDTO = TestDataProvider.getPatientRequestDTO();
        responseListDTO = TestDataProvider.getResponseListDTO();
        //when
        when(patientTrackerService.searchPatients(requestDTO)).thenReturn(responseListDTO);
        //then
        actualResponse = patientService.searchPatients(requestDTO);
        Assertions.assertEquals(responseListDTO, actualResponse);
        Assertions.assertEquals(responseListDTO.getTotalCount(), actualResponse.getTotalCount());
    }

    @Test
    @DisplayName("PatientAdvanceSearch Test")
    void patientAdvanceSearch() {
        //given
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        ResponseListDTO responseListDTO = new ResponseListDTO();
        //when
        when(patientTrackerService.patientAdvanceSearch(requestDTO)).thenReturn(responseListDTO);
        //then
        ResponseListDTO actualResponse = patientService.patientAdvanceSearch(requestDTO);
        Assertions.assertEquals(responseListDTO, actualResponse);

        //given
        requestDTO = TestDataProvider.getPatientRequestDTO();
        responseListDTO = TestDataProvider.getResponseListDTO();
        //when
        when(patientTrackerService.patientAdvanceSearch(requestDTO)).thenReturn(responseListDTO);
        //then
        actualResponse = patientService.patientAdvanceSearch(requestDTO);
        Assertions.assertEquals(responseListDTO, actualResponse);
        Assertions.assertEquals(responseListDTO.getTotalCount(), actualResponse.getTotalCount());
    }

    @ParameterizedTest
    @DisplayName("RemovePatientDetailsWithInvalidId Test")
    @CsvSource({", ", ", 1", "1,"})
    void removePatientDetailsWithInvalidId(Long id, Long patientTrackId) {
        //given
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        requestDTO.setId(id);
        requestDTO.setPatientTrackId(patientTrackId);

        //then
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientService.removePatientDetails(requestDTO));
    }

    @Test
    @DisplayName("RemovePatientDetailsWithNull Test")
    void removePatientDetailsWithNull() {
        //given
        PatientRequestDTO requestDTO = TestDataProvider.getPatientRequestDTO();
        Patient patient = null;
        Long tenantId = null;

        //when
        when(patientRepository.findByIdAndIsDeletedAndTenantId(requestDTO.getId(),
                Constants.BOOLEAN_FALSE, tenantId)).thenReturn(patient);

        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.removePatientDetails(requestDTO));
    }

    @Test
    @DisplayName("removePatientDetailsWithTrackerNull Test")
    void removePatientDetailsWithTrackerNull() {
        //given
        PatientRequestDTO requestDTO = TestDataProvider.getPatientRequestDTO();
        Patient patient = TestDataProvider.getPatient();
        Long tenantId = 4l;
        PatientTracker patientTracker = null;
        MockedStatic<UserSelectedTenantContextHolder>
                userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);

        //when
        userSelectedTenantContextHolder.when(UserSelectedTenantContextHolder::get).thenReturn(tenantId);
        when(patientRepository.findByIdAndIsDeletedAndTenantId(requestDTO.getId(),
                Constants.BOOLEAN_FALSE, tenantId)).thenReturn(patient);
        when(patientTrackerService.getPatientTrackerByIdAndStatus(requestDTO.getPatientTrackId(),
                tenantId, Constants.ENROLLED)).thenReturn(patientTracker);

        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.removePatientDetails(requestDTO));
        userSelectedTenantContextHolder.close();
    }

    @Test
    @DisplayName("removePatientDetails Test")
    void removePatientDetails() {
        //given
        PatientRequestDTO requestDTO = TestDataProvider.getPatientRequestDTO();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setDeleteReason("patient is dead");
        patientTracker.setDeleteOtherReason("Patient is Not Available");
        Long tenantId = 4l;
        Patient patient = TestDataProvider.getPatient();
        Patient exisitingPatient = patient;
        MockedStatic<UserSelectedTenantContextHolder>
                userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);
        List<BpLog> bpLogsList = List.of(TestDataProvider.getBpLog());
        List<GlucoseLog> glucoseLogs = List.of(TestDataProvider.getGlucoseLog());
        List<RedRiskNotification> redRiskNotifications = List.of(TestDataProvider.getRedRiskNotification());
        List<CustomizedModule> customizedModules = List.of(TestDataProvider.getCustomizedModule());
        List<Prescription> prescriptions = List.of(TestDataProvider.getPrescription());
        List<PrescriptionHistory> prescriptionHistories = List.of(TestDataProvider.getPrescriptionHistory());
        List<PatientLabTest> patientLabTests = List.of(TestDataProvider.getPatientLabTest());
        List<PatientLabTestResult> patientLabTestResults = List.of(TestDataProvider.getPatientLabTestResultData());
        List<PatientLifestyle> patientLifestyles = List.of(TestDataProvider.getPatientLifestyle());
        List<PatientNutritionLifestyle> lifestyles = List.of(TestDataProvider.getPatientNutritionLifeStyle());
        List<MentalHealth> mentalHealths = List.of(TestDataProvider.getMentalHealth());
        List<PatientMedicalReview> medicalReviews = List.of(TestDataProvider.getPatientMedicalReview());
        List<PatientTransfer> patientTransfers = List.of(TestDataProvider.getPatientTransfer());
        List<PatientAssessment> patientAssessments = List.of(TestDataProvider.getPatientAssessment());
        List<PatientVisit> patientVisits = List.of(TestDataProvider.getPatientVisit());
        List<PatientComorbidity> comorbidities = List.of(TestDataProvider.getPatientComorbidity());
        List<PatientComplication> complications = List.of(TestDataProvider.getPatientComplication());
        List<PatientCurrentMedication> currentMedications = List.of(TestDataProvider.getPatientCurrentMedication());
        List<PatientDiagnosis> patientDiagnoses = List.of(TestDataProvider.getPatientDiagnosis());
        List<PatientMedicalCompliance> medicalCompliances = List.of(TestDataProvider.getPatientMedicalCompliance());
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        List<PatientSymptom> patientSymptoms = List.of(TestDataProvider.getPatientSymptom());
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        List<PatientPsychology> patientPsychologies = List.of(TestDataProvider.getPatientPsychology());

        //when
        userSelectedTenantContextHolder.when(UserSelectedTenantContextHolder::get).thenReturn(tenantId);
        when(patientRepository.findByIdAndIsDeletedAndTenantId(requestDTO.getId(),
                Constants.BOOLEAN_FALSE, tenantId)).thenReturn(exisitingPatient);
        when(patientTrackerService.getPatientTrackerByIdAndStatus(requestDTO.getPatientTrackId(),
                tenantId, Constants.ENROLLED)).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);

        when(bpLogRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(bpLogsList);
        when(bpLogRepository.saveAll(bpLogsList)).thenReturn(bpLogsList);

        when(glucoseLogRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(glucoseLogs);
        when(glucoseLogRepository.saveAll(glucoseLogs)).thenReturn(glucoseLogs);

        when(redRiskNotificationRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(redRiskNotifications);
        when(redRiskNotificationRepository.saveAll(redRiskNotifications)).thenReturn(redRiskNotifications);

        when(customizedModuleRepository.findBypatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(customizedModules);
        when(customizedModuleRepository.saveAll(customizedModules)).thenReturn(customizedModules);

        when(prescriptionRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(prescriptions);
        when(prescriptionRepository.saveAll(prescriptions)).thenReturn(prescriptions);

        when(prescriptionHistoryRepository.findBypatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(prescriptionHistories);
        when(prescriptionHistoryRepository.saveAll(prescriptionHistories)).thenReturn(prescriptionHistories);

        when(labTestRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(patientLabTests);
        when(labTestRepository.saveAll(patientLabTests)).thenReturn(patientLabTests);

        when(labTestResultRepository.findBypatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(patientLabTestResults);
        when(labTestResultRepository.saveAll(patientLabTestResults)).thenReturn(patientLabTestResults);

        when(patientLifestyleRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(patientLifestyles);
        when(patientLifestyleRepository.saveAll(patientLifestyles)).thenReturn(patientLifestyles);

        when(nutritionLifestyleRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(lifestyles);
        when(nutritionLifestyleRepository.saveAll(lifestyles)).thenReturn(lifestyles);

        when(mentalHealthRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(mentalHealths);
        when(mentalHealthRepository.saveAll(mentalHealths)).thenReturn(mentalHealths);

        when(medicalReviewRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(medicalReviews);
        when(medicalReviewRepository.saveAll(medicalReviews)).thenReturn(medicalReviews);

        when(patientTransferRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(patientTransfers);
        when(patientTransferRepository.saveAll(patientTransfers)).thenReturn(patientTransfers);

        when(patientAssessmentRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(patientAssessments);
        when(patientAssessmentRepository.saveAll(patientAssessments)).thenReturn(patientAssessments);

        when(patientVisitRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(patientVisits);
        when(patientVisitRepository.saveAll(patientVisits)).thenReturn(patientVisits);

        when(comorbidityRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(comorbidities);
        when(comorbidityRepository.saveAll(comorbidities)).thenReturn(comorbidities);

        when(complicationRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(complications);
        when(complicationRepository.saveAll(complications)).thenReturn(complications);

        when(medicationRepository.findByPatientTrackIdAndIsDeleted(requestDTO.getPatientTrackId(),
                Constants.BOOLEAN_TRUE)).thenReturn(currentMedications);
        when(medicationRepository.saveAll(currentMedications)).thenReturn(currentMedications);

        when(diagnosisRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(patientDiagnoses);
        when(diagnosisRepository.saveAll(patientDiagnoses)).thenReturn(patientDiagnoses);

        when(medicalComplianceRepository.findBypatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(medicalCompliances);
        when(medicalComplianceRepository.saveAll(medicalCompliances)).thenReturn(medicalCompliances);

        when(pregnancyDetailsRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(pregnancyDetailsRepository.findBypatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(List.of(pregnancyDetails));
        when(pregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);

        when(symptomRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(patientSymptoms);
        when(symptomRepository.saveAll(patientSymptoms)).thenReturn(patientSymptoms);

        when(treatmentPlanRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(List.of(treatmentPlan));
        when(treatmentPlanRepository.save(treatmentPlan)).thenReturn(treatmentPlan);

        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(patientRepository.save(exisitingPatient)).thenReturn(exisitingPatient);

        when(patientPsychologyRepository.findByPatientTrackId(TestConstants.ONE)).thenReturn(patientPsychologies);
        when(patientPsychologyRepository.saveAll(patientPsychologies)).thenReturn(patientPsychologies);

        //then
        Patient actualPatient = patientService.removePatientDetails(requestDTO);
        userSelectedTenantContextHolder.close();
        Assertions.assertEquals(patient, actualPatient);
    }

    @Test
    @DisplayName("CreatePatientWithDuplicate Test")
    void createPatientWithDuplicate() {
        //given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        EnrollmentRequestDTO requestDTO = TestDataProvider.getEnrollmentRequestDto();
        requestDTO.setPatientTrackId(null);
        patientTracker.setPatientStatus(Constants.ENROLLED);

        //when
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted(requestDTO.getBioData()
                .getNationalId().toUpperCase(), requestDTO.getBioData().getCountry(), Constants.BOOLEAN_FALSE))
                .thenReturn(patientTracker);

        //then
        Assertions.assertThrows(DataConflictException.class, () -> patientService.createPatient(requestDTO));

        //given
        requestDTO.setPatientTrackId(1l);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(patientTracker);
        Assertions.assertThrows(DataConflictException.class, () -> patientService.createPatient(requestDTO));
    }

    @Test
    @DisplayName("CreatePatientWithOrganizationNull Test")
    void createPatientWithOrganizationNull() {
        //given
        Patient enrollPatient = TestDataProvider.getPatient();
        enrollPatient.setCountryId(1l);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        EnrollmentRequestDTO requestDTO = TestDataProvider.getEnrollmentRequestDto();
        PatientTracker exisitingPatientTracker = null;
        Site site = null;
        ResponseEntity<Site> response = new ResponseEntity<>(site, HttpStatus.OK);
        TestDataProvider.init();
        Organization organization = null;
        ResponseEntity<Organization> organizationResponse = new ResponseEntity<>(organization, HttpStatus.OK);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId()))
                .thenReturn(exisitingPatientTracker);
        when(patientMapper.setPatient(requestDTO.getBioData(), requestDTO)).thenReturn(enrollPatient);
        when(patientRepository.save(enrollPatient)).thenReturn(enrollPatient);
        TestDataProvider.getStaticMock();
        SimpleJdbcCall jdbcCall = new SimpleJdbcCall(dataSource).withFunctionName(Constants.UPDATE_VIRTUAL_ID);
        when(userApiInterface.getOrganizationByFormDataIdAndName(Constants.AUTH_TOKEN_SUBJECT,
                1l, enrollPatient.getCountryId(), Constants.COUNTRY)).thenReturn(organizationResponse);

        //then
        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.createPatient(requestDTO));
        TestDataProvider.cleanUp();
    }

    //@Test(jdbc call)
    @DisplayName("CreatePatientWithSiteNull Test")
    void createPatientWithSiteNull() {
        //given
        Patient patient = TestDataProvider.getPatient();
        Patient enrollPatient = TestDataProvider.getPatient();
        EnrollmentRequestDTO requestDTO = TestDataProvider.getEnrollmentRequestDto();
        PatientTracker exisitingPatientTracker = null;
        Site site = null;
        ResponseEntity<Site> response = new ResponseEntity<>(site, HttpStatus.OK);
        TestDataProvider.init();
        Organization organization = TestDataProvider.getOrganization();
        ResponseEntity<Organization> organizationResponse = new ResponseEntity<>(organization, HttpStatus.OK);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId()))
                .thenReturn(exisitingPatientTracker);
        when(patientMapper.setPatient(requestDTO.getBioData(), requestDTO)).thenReturn(patient);
        when(patientRepository.save(enrollPatient)).thenReturn(enrollPatient);
        TestDataProvider.getStaticMock();
        SimpleJdbcCall jdbcCall = new SimpleJdbcCall(dataSource).withFunctionName(Constants.UPDATE_VIRTUAL_ID);
        when(userApiInterface.getOrganizationByFormDataIdAndName(Constants.AUTH_TOKEN_SUBJECT,
                1l, enrollPatient.getCountryId(), Constants.COUNTRY)).thenReturn(organizationResponse);
        SqlParameterSource in = new MapSqlParameterSource().addValue(Constants.INPUT_ID, patient.getId())
                .addValue(Constants.INPUT_TENANT_ID, organization.getId());
        Long virtualId = jdbcCall.executeFunction(Long.class, in);

        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT,
                1l, enrollPatient.getSiteId())).thenReturn(response);

        //then
        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.createPatient(requestDTO));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("GetPatientDetailsWithNull Test")
    void getPatientDetailsWithNull() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        PatientTracker patientTracker = null;

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);

        //then
        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.getPatientDetails(requestDTO));

    }

    @Test
    @DisplayName("UpdatePregnancyDetailsWithNull Test")
    void updatePregnancySDetailsWithNull() {
        //given
        PregnancyDetailsDTO requestDTO = TestDataProvider.getPregnancyDetails();
        requestDTO.setPatientTrackId(null);

        //then
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientService.updatePregnancyDetails(requestDTO));

        //given
        requestDTO.setPatientTrackId(1l);
        PatientPregnancyDetails pregnancyDetails = null;

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);

        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.updatePregnancyDetails(requestDTO));

        //given
        MockedStatic<ConversionUtil> conversionUtil = mockStatic(ConversionUtil.class);
        requestDTO.setUnitMeasurement(UnitConstants.IMPERIAL);

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        conversionUtil.when(() -> ConversionUtil.convertTemperature(requestDTO.getTemperature(),
                UnitConstants.METRIC)).thenReturn(requestDTO.getTemperature());

        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.updatePregnancyDetails(requestDTO));
        conversionUtil.close();
    }

    @Test
    @DisplayName("UpdatePregnancyDetails Test")
    void updatePregnancyDetails() {
        //given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setIsPregnant(Constants.BOOLEAN_FALSE);
        PregnancyDetailsDTO requestDTO = TestDataProvider.getPregnancyDetails();
        requestDTO.setPatientPregnancyId(TestConstants.ONE);
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        requestDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        MockedStatic<ConversionUtil> conversionUtil = mockStatic(ConversionUtil.class);
        pregnancyDetails.setDiagnosis(List.of(Constants.NONE));
        pregnancyDetails.setIsLatest(Boolean.FALSE);
        pregnancyDetails.setConfirmDiagnosis(List.of(Constants.NONE));
        patientTracker.setIsConfirmDiagnosis(Boolean.FALSE);
        requestDTO.setActualDeliveryDate(new Date());

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        when(mapper.map(requestDTO, PatientPregnancyDetails.class)).thenReturn(pregnancyDetails);
        when(pregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        conversionUtil.when(() -> ConversionUtil.convertTemperature(requestDTO.getTemperature(),
                UnitConstants.METRIC)).thenReturn(requestDTO.getTemperature());
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(), Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        when(pregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        //then
        PatientPregnancyDetails actualDetails = patientService.updatePregnancyDetails(requestDTO);
        Assertions.assertEquals(pregnancyDetails, actualDetails);
        Assertions.assertEquals(pregnancyDetails.getTemperature(), actualDetails.getTemperature());
        Assertions.assertEquals(pregnancyDetails.getDiagnosis(), actualDetails.getDiagnosis());
        Assertions.assertFalse(pregnancyDetails.getIsLatest());

        //given
        pregnancyDetails.setDiagnosis(List.of(Constants.CULTURE_VALUE_DIAGNOSIS));

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        when(mapper.map(requestDTO, PatientPregnancyDetails.class)).thenReturn(pregnancyDetails);
        when(pregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);

        //then
        actualDetails = patientService.updatePregnancyDetails(requestDTO);
        conversionUtil.close();
        Assertions.assertEquals(pregnancyDetails, actualDetails);
        Assertions.assertEquals(pregnancyDetails.getTemperature(), actualDetails.getTemperature());
        Assertions.assertEquals(pregnancyDetails.getDiagnosis(), actualDetails.getDiagnosis());
    }

    @Test
    @DisplayName("GetPregnancyDetailsWithNull Test")
    void getPregnancyDetailsWithNull() {
        //given
        GetRequestDTO requestDTO = new GetRequestDTO();

        //then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.getPregnancyDetails(requestDTO));
    }

    @Test
    @DisplayName("GetPregnancyDetailsWithPregnancyIdNull Test")
    void getPregnancyDetailsWithPregnancyIdNull() {
        //given
        GetRequestDTO requestDTO = TestDataProvider.getGetRequestDTO();
        requestDTO.setPatientPregnancyId(null);

        //when
        when(pregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(requestDTO.getPatientTrackId(),
                Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(null);

        //then
        PregnancyDetailsDTO actualDetails = patientService.getPregnancyDetails(requestDTO);
        Assertions.assertEquals(null, actualDetails);

        //given
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        requestDTO.setPatientPregnancyId(1L);
        TestDataProvider.init();
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetails();

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(1L, Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        TestDataProvider.getStaticMock();
        when(mapper.map(pregnancyDetails, PregnancyDetailsDTO.class)).thenReturn(pregnancyDetailsDTO);

        //then
        actualDetails = patientService.getPregnancyDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(pregnancyDetailsDTO, actualDetails);

        //given
        TestDataProvider.init();
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.getCountry().setUnitMeasurement(UnitConstants.IMPERIAL);

        //when
        when(pregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(requestDTO.getPatientTrackId(),
                Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        TestDataProvider.getStaticMock();
        when(mapper.map(pregnancyDetails, PregnancyDetailsDTO.class)).thenReturn(pregnancyDetailsDTO);

        //then
        actualDetails = patientService.getPregnancyDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(pregnancyDetailsDTO, actualDetails);

    }

    @Test
    @DisplayName("GetPregnancyDetailsWithUnitImperial Test")
    void getPregnancyDetailsWithUnitImperial() {
        //given
        GetRequestDTO requestDTO = TestDataProvider.getGetRequestDTO();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetails();
        UserDTO userDTO = TestDataProvider.getUserDTO();
        Country country = TestDataProvider.getCountry();
        country.setUnitMeasurement(UnitConstants.IMPERIAL);
        userDTO.setCountry(country);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        MockedStatic<ConversionUtil> conversionUtil = mockStatic(ConversionUtil.class);

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        userContextHolder.when(() -> UserContextHolder.getUserDto()).thenReturn(userDTO);
        conversionUtil.when(() -> ConversionUtil.convertTemperature(pregnancyDetails.getTemperature(),
                UnitConstants.IMPERIAL)).thenReturn(pregnancyDetails.getTemperature());
        when(mapper.map(pregnancyDetails, PregnancyDetailsDTO.class)).thenReturn(pregnancyDetailsDTO);

        //then
        PregnancyDetailsDTO actualDetails = patientService.getPregnancyDetails(requestDTO);
        userContextHolder.close();
        conversionUtil.close();
        Assertions.assertEquals(pregnancyDetailsDTO, actualDetails);
        Assertions.assertEquals(pregnancyDetailsDTO.getPatientPregnancyId(), actualDetails.getPatientPregnancyId());
        Assertions.assertEquals(pregnancyDetailsDTO.getPatientTrackId(), actualDetails.getPatientTrackId());
    }

    @Test
    @DisplayName("GetPregnancyDetails Test")
    void getPregnancyDetails() {
        //given
        GetRequestDTO requestDTO = TestDataProvider.getGetRequestDTO();
        requestDTO.setPatientPregnancyId(1l);
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        TestDataProvider.init();
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetails();

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        TestDataProvider.getStaticMock();
        when(mapper.map(pregnancyDetails, PregnancyDetailsDTO.class)).thenReturn(pregnancyDetailsDTO);

        //then
        PregnancyDetailsDTO actualDetails = patientService.getPregnancyDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(pregnancyDetailsDTO, actualDetails);

        //given
        TestDataProvider.init();
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.getCountry().setUnitMeasurement(UnitConstants.IMPERIAL);

        //when
        when(pregnancyDetailsRepository.findByIdAndIsDeleted(requestDTO.getPatientPregnancyId(),
                Constants.BOOLEAN_FALSE)).thenReturn(pregnancyDetails);
        TestDataProvider.getStaticMock();
        when(mapper.map(pregnancyDetails, PregnancyDetailsDTO.class)).thenReturn(pregnancyDetailsDTO);

        //then
        actualDetails = patientService.getPregnancyDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(pregnancyDetailsDTO, actualDetails);
    }

    @Test
    @DisplayName("CreatePregnancyDetailsWithNull Test")
    void createPregnancyDetailsWithNull() {
        //given
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();

        //then
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientService.createPregnancyDetails(pregnancyDetailsDTO));
    }

    @Test
    @DisplayName("createPregnancyDetails Test")
    void createPregnancyDetails() {
        //given
        PregnancyDetailsDTO requestDTO = TestDataProvider.getPregnancyDetails();
        requestDTO.setUnitMeasurement(UnitConstants.METRIC);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(patientTracker);
        when(mapper.map(requestDTO, PatientPregnancyDetails.class)).thenReturn(pregnancyDetails);
        when(pregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        doNothing().when(mapper).map(pregnancyDetails, requestDTO);

        //then
        PregnancyDetailsDTO actualDetails = patientService.createPregnancyDetails(requestDTO);
        Assertions.assertEquals(requestDTO, actualDetails);
        Assertions.assertEquals(requestDTO.getPatientTrackId(), actualDetails.getPatientTrackId());
        Assertions.assertEquals(requestDTO.getPatientPregnancyId(), actualDetails.getPatientPregnancyId());

        //given
        requestDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        MockedStatic<ConversionUtil> conversionUtil = mockStatic(ConversionUtil.class);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getPatientTrackId())).thenReturn(patientTracker);
        when(mapper.map(requestDTO, PatientPregnancyDetails.class)).thenReturn(pregnancyDetails);
        when(pregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        conversionUtil.when(() -> ConversionUtil.convertTemperature(requestDTO.getTemperature(),
                UnitConstants.METRIC)).thenReturn(requestDTO.getTemperature());
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        doNothing().when(mapper).map(pregnancyDetails, requestDTO);

        //then
        actualDetails = patientService.createPregnancyDetails(requestDTO);
        conversionUtil.close();
        Assertions.assertEquals(requestDTO, actualDetails);
        Assertions.assertEquals(requestDTO.getPatientTrackId(), actualDetails.getPatientTrackId());
        Assertions.assertEquals(requestDTO.getPatientPregnancyId(), actualDetails.getPatientPregnancyId());
    }

    @Test
    @DisplayName("GetPatientDetails Test")
    void getPatientDetails() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setScreeningLogId(1l);
        patientTracker.setCreatedAt(new Date());
        patientTracker.setIsPregnant(Constants.BOOLEAN_TRUE);
        patientTracker.setCountryId(1L);
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setEnrollmentAt(null);
        TestDataProvider.init();
        BpLog bpLog = TestDataProvider.getBpLog();
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        Date date = new Date();
        pregnancyDetails.setLastMenstrualPeriodDate(date);
        pregnancyDetails.setEstimatedDeliveryDate(date);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        TestDataProvider.getStaticMock();
        when(bpLogService.getBpLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(bpLog);
        when(glucoseLogService.getGlucoseLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(glucoseLog);
        when(screeningLogService.getByIdAndIsLatest(patientTracker.getScreeningLogId())).thenReturn(screeningLog);
        when(pregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(),
                Boolean.TRUE, Boolean.FALSE)).thenReturn(pregnancyDetails);

        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(date, patientTrackerDTO.getEstimatedDeliveryDate());
        Assertions.assertEquals(date, patientTrackerDTO.getLastMenstrualPeriodDate());
    }

    @Test
    @DisplayName("GetPatientDetails with patient tracker id Test")
    void getPatientDetailsWithPatientTrackerId() {
        //given
        TestDataProvider.init();
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setScreeningLogId(1l);
        patientTracker.setCreatedAt(new Date());
        patientTracker.setIsPregnant(Constants.BOOLEAN_TRUE);
        patientTracker.setCountryId(1L);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setEnrollmentAt(null);
        BpLog bpLog = TestDataProvider.getBpLog();
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        Date date = new Date();
        pregnancyDetails.setLastMenstrualPeriodDate(date);
        pregnancyDetails.setEstimatedDeliveryDate(date);

        // setup
        Patient patient = TestDataProvider.getPatient();
        Country country = setUpPatientCountryDependencies(patient);
        County county = setUpPatientCountyDependencies(patient);
        Subcounty subcounty = setUpPatientSubCountyDependencies(patient);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        TestDataProvider.getStaticMock();
        when(bpLogService.getBpLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(bpLog);
        when(glucoseLogService.getGlucoseLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(glucoseLog);
        when(screeningLogService.getByIdAndIsLatest(patientTracker.getScreeningLogId())).thenReturn(screeningLog);
        when(pregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(),
                Boolean.TRUE, Boolean.FALSE)).thenReturn(pregnancyDetails);
        when(patientRepository.findByIdAndIsDeleted(anyLong(), eq(Boolean.FALSE))).thenReturn(patient);

        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(country.getName(), actualTrackerDTO.getCountryName());
    }


    @Test
    void getPatientDetailsWithMentalHealthDiagnosis() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        requestDTO.setAssessmentRequired(false);
        requestDTO.setPrescriberRequired(false);
        requestDTO.setPrescriberRequired(false);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setCreatedAt(new Date());
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setConfirmDiagnosis(Arrays.asList(Constants.ANXIETY, Constants.DEPRESSION, Constants.DIABETES_MELLITUS_TYPE_1));
        patientTrackerDTO.setEnrollmentAt(null);
        TestDataProvider.init();

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        TestDataProvider.getStaticMock();
        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, actualTrackerDTO.getIsGad7());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, actualTrackerDTO.getIsPhq9());
    }

    @Test
    void getPatientDetailsWithPhq4HighScore() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        requestDTO.setAssessmentRequired(false);
        requestDTO.setPrescriberRequired(false);
        requestDTO.setPrescriberRequired(false);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setCreatedAt(new Date());
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setPhq4FirstScore(2);
        patientTrackerDTO.setPhq4SecondScore(3);
        patientTrackerDTO.setEnrollmentAt(null);
        TestDataProvider.init();

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        TestDataProvider.getStaticMock();

        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, actualTrackerDTO.getIsGad7());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, actualTrackerDTO.getIsPhq9());
    }

    @Test
    void getPatientDetailsWithPhq4lowScore() {
        //given
        TestDataProvider.init();
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        requestDTO.setAssessmentRequired(false);
        requestDTO.setPrescriberRequired(false);
        requestDTO.setPrescriberRequired(false);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setCreatedAt(new Date());
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setPhq4FirstScore(1);
        patientTrackerDTO.setPhq4SecondScore(1);
        patientTrackerDTO.setEnrollmentAt(null);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        TestDataProvider.getStaticMock();
        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(Constants.BOOLEAN_FALSE, actualTrackerDTO.getIsGad7());
        Assertions.assertEquals(Constants.BOOLEAN_FALSE, actualTrackerDTO.getIsPhq9());
    }

    @Test
    void getPatientDetailsWithoutDiagnosis() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        requestDTO.setAssessmentRequired(false);
        requestDTO.setPrescriberRequired(false);
        requestDTO.setPrescriberRequired(false);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setCreatedAt(new Date());
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setConfirmDiagnosis(null);
        patientTrackerDTO.setEnrollmentAt(null);
        TestDataProvider.init();

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        TestDataProvider.getStaticMock();
        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(Constants.BOOLEAN_FALSE, actualTrackerDTO.getIsGad7());
        Assertions.assertEquals(Constants.BOOLEAN_FALSE, actualTrackerDTO.getIsPhq9());
    }

    @Test
    @DisplayName("GetPatientDetailsWithNegative Test")
    void getPatientDetailsWithNegative() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setScreeningLogId(1l);
        patientTracker.setEnrollmentAt(new Date());
        patientTracker.setCreatedAt(new Date());
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setEnrollmentAt(new Date());
        patientTrackerDTO.setPhq4FirstScore(Constants.TWO);
        patientTrackerDTO.setPhq4SecondScore(Constants.TWO);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        Country country = TestDataProvider.getCountry();
        country.setUnitMeasurement(UnitConstants.IMPERIAL);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        BpLog bpLog = TestDataProvider.getBpLog();
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(bpLogService.getBpLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(bpLog);
        when(glucoseLogService.getGlucoseLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(glucoseLog);
        when(screeningLogService.getByIdAndIsLatest(patientTracker.getScreeningLogId())).thenReturn(screeningLog);

        //then
        PatientTrackerDTO actualTrackerDTO = patientService.getPatientDetails(requestDTO);
        userContextHolder.close();
        Assertions.assertEquals(patientTrackerDTO, actualTrackerDTO);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualTrackerDTO.getPatientId());
        Assertions.assertEquals(patientTrackerDTO.getPhq4FirstScore(), actualTrackerDTO.getPhq4FirstScore());
    }

    @Test
    @DisplayName("GetPatientLifeStyleDetailsWithNull Test")
    void getPatientLifeStyleDetailsWithNull() {
        //given
        CommonRequestDTO requestDTO = new CommonRequestDTO();

        //then
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientService.getPatientLifeStyleDetails(requestDTO));

    }

    @Test
    @DisplayName("GetPatientLifeStyleDetails Test")
    void getPatientLifeStyleDetails() {
        //given
        CommonRequestDTO requestDTO = TestDataProvider.getRequestDto();
        PatientLifestyle patientLifestyle = TestDataProvider.getPatientLifestyle();
        List<PatientLifestyle> lifestyles = null;
        List<Lifestyle> lifestyleList = List.of(TestDataProvider.getLifestyle());
        List<LifestyleDTO> response = new ArrayList<>();

        //when
        when(patientLifestyleRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(lifestyles);

        //then
        List<LifestyleDTO> actualResponse = patientService.getPatientLifeStyleDetails(requestDTO);
        Assertions.assertEquals(response, actualResponse);

        //given
        response = List.of(new LifestyleDTO(null, Constants.NAME, Constants.DIABETES, null));
        lifestyles = List.of(patientLifestyle);
        List<Long> ids = List.of(1l);

        //when
        when(patientLifestyleRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(lifestyles);
        when(lifestyleService.getLifestylesByIds(ids)).thenReturn(lifestyleList);

        //then
        actualResponse = patientService.getPatientLifeStyleDetails(requestDTO);
        Assertions.assertEquals(response, actualResponse);
    }

    @Test
    @DisplayName("GetPatientDetailsWithImperial Test")
    void getPatientDetailsWithImperial() {
        //given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setInitialReview(Constants.BOOLEAN_TRUE);
        patientTracker.setPatientId(null);
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        requestDTO.setAssessmentRequired(Constants.BOOLEAN_FALSE);
        requestDTO.setPrescriberRequired(Constants.BOOLEAN_TRUE);
        requestDTO.setLifeStyleRequired(Constants.BOOLEAN_TRUE);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        UserDTO userDTO = TestDataProvider.getUserDTO();
        Country country = TestDataProvider.getCountry();
        country.setUnitMeasurement(UnitConstants.IMPERIAL);
        userDTO.setCountry(country);
        UserListDTO userListDTO = TestDataProvider.getUserListDTO();
        PrescriptionHistory prescriptionHistory = TestDataProvider.getPrescriptionHistory();
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        MockedStatic<ConversionUtil> conversionUtil = mockStatic(ConversionUtil.class);
        Prescription prescription = TestDataProvider.getPrescription();
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userSelectedTenantContextHolder
                = mockStatic(UserSelectedTenantContextHolder.class);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        userContextHolder.when(() -> UserContextHolder.getUserDto()).thenReturn(userDTO);
        when(prescriptionRepository.findFirstByPatientTrackIdAndTenantIdOrderByUpdatedByDesc(1l,
                4l)).thenReturn(prescription);
        conversionUtil.when(() -> ConversionUtil.calculatePatientAge(32,
                patientTracker.getCreatedAt())).thenReturn(patientTrackerDTO.getAge());
        commonUtil.when(() -> CommonUtil.getAuthToken()).thenReturn(Constants.AUTH_TOKEN_SUBJECT);
        userSelectedTenantContextHolder.when(() -> UserSelectedTenantContextHolder.get()).thenReturn(4l);
        when(userApiInterface.getPrescriberDetails(Constants.AUTH_TOKEN_SUBJECT,
                4l, prescription.getUpdatedBy())).thenReturn(userListDTO);
        when(prescriptionHistoryRepository
                .findFirstByPatientTrackIdAndPrescriptionFilledDaysGreaterThanOrderByUpdatedAtDesc(1l,
                        Constants.ZERO)).thenReturn(prescriptionHistory);

        //then
        PatientTrackerDTO actualPatient = patientService.getPatientDetails(requestDTO);
        userContextHolder.close();
        commonUtil.close();
        userSelectedTenantContextHolder.close();
        Assertions.assertEquals(patientTrackerDTO, actualPatient);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualPatient.getPatientId());
        Assertions.assertEquals(patientTrackerDTO.getAge(), actualPatient.getAge());
    }

    @Test
    @DisplayName("GetPatientDetailsWithBioMetrics Test")
    void getPatientDetailsWithBioMetrics() {
        //given
        PatientGetRequestDTO requestDTO = TestDataProvider.getPatientGetRequestDTO();
        requestDTO.setAssessmentRequired(Constants.BOOLEAN_TRUE);
        requestDTO.setLifeStyleRequired(Constants.BOOLEAN_TRUE);
        requestDTO.setPrescriberRequired(Constants.BOOLEAN_FALSE);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setInitialReview(Constants.BOOLEAN_FALSE);
        patientTracker.setPatientId(null);
        PatientTrackerDTO patientTrackerDTO = TestDataProvider.getPatientTrackerDTO();
        patientTrackerDTO.setHeight(173.6);
        patientTrackerDTO.setWeight(73.5);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        Country country = TestDataProvider.getCountry();
        country.setUnitMeasurement(UnitConstants.IMPERIAL);
        userDTO.setCountry(country);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        MockedStatic<ConversionUtil> conversionUtil = mockStatic(ConversionUtil.class);

        //when
        when(patientTrackerService.getPatientTrackerById(requestDTO.getId())).thenReturn(patientTracker);
        when(mapper.map(patientTracker, PatientTrackerDTO.class)).thenReturn(patientTrackerDTO);
        userContextHolder.when(() -> UserContextHolder.getUserDto()).thenReturn(userDTO);
        conversionUtil.when(() -> ConversionUtil.convertHeight(patientTrackerDTO.getHeight(),
                UnitConstants.IMPERIAL)).thenReturn(patientTrackerDTO.getHeight());
        conversionUtil.when(() -> ConversionUtil.convertWeight(patientTrackerDTO.getWeight(),
                UnitConstants.IMPERIAL)).thenReturn(patientTrackerDTO.getWeight());
        when(bpLogService.getBpLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(null);
        when(glucoseLogService.getGlucoseLogByPatientTrackIdAndIsLatest(requestDTO.getId(),
                Constants.BOOLEAN_TRUE)).thenReturn(null);
        when(screeningLogService.getByIdAndIsLatest(1l)).thenReturn(null);

        //then
        PatientTrackerDTO actualPatient = patientService.getPatientDetails(requestDTO);
        userContextHolder.close();
        conversionUtil.close();
        Assertions.assertEquals(patientTrackerDTO, actualPatient);
        Assertions.assertEquals(patientTrackerDTO.getPatientId(), actualPatient.getPatientId());
        Assertions.assertEquals(patientTrackerDTO.getAge(), actualPatient.getAge());
    }

    @ParameterizedTest
    @DisplayName("UpdatePatientDetailsWithIdNull Test")
    @CsvSource({" , ", " , 1", "1, "})
    void updatePatientDetailsWithIdNull(Long id, Long patientTrackId) {
        //given
        PatientDetailDTO patientDetailDTO = new PatientDetailDTO();
        patientDetailDTO.setId(id);
        patientDetailDTO.setPatientTrackId(patientTrackId);

        //then
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> patientService.updatePatientDetails(patientDetailDTO));
    }

    @Test
    @DisplayName("UpdatePatientDetailsWithPatientNull Test")
    void updatePatientDetailsWithPatientNull() {
        //given
        PatientDetailDTO patientDetailDTO = TestDataProvider.getPatientDetailsDTO();
        Patient patient = null;
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(patientRepository.findByIdAndIsDeletedAndTenantId(1l,
                Constants.BOOLEAN_FALSE, 4l)).thenReturn(patient);

        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.updatePatientDetails(patientDetailDTO));
        TestDataProvider.cleanUp();

    }

    @Test
    @DisplayName("UpdatePatientDetailsWithTrackerNull Test")
    void updatePatientDetailsWithTrackerNull() {
        //given
        PatientDetailDTO patientDetailDTO = TestDataProvider.getPatientDetailsDTO();
        Patient patient = TestDataProvider.getPatient();
        PatientTracker patientTracker = null;
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(patientRepository.findByIdAndIsDeletedAndTenantId(1l,
                Constants.BOOLEAN_FALSE, 1l)).thenReturn(patient);
        when(patientTrackerService.getPatientTrackerByIdAndStatus(patientDetailDTO.getPatientTrackId(),
                1l, Constants.ENROLLED)).thenReturn(patientTracker);

        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.updatePatientDetails(patientDetailDTO));
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("UpdatePatientDetails Test")
    void updatePatientDetails() {
        //given
        PatientDetailDTO patientDetailDTO = TestDataProvider.getPatientDetailsDTO();
        Patient patient = TestDataProvider.getPatient();
        patientDetailDTO.setHeight(5.5f);
        patientDetailDTO.setWeight(55.5f);
        patientDetailDTO.setBmi(32.5f);
        patientDetailDTO.setPhoneNumber(Constants.PHONE_NUMBER);
        patientDetailDTO.setFirstName(Constants.FIRST_NAME);
        patientDetailDTO.setLastName(Constants.LAST_NAME);
        patientDetailDTO.setGender(Constants.GENDER_MALE);
        Patient existingPatient = patient;
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(patientRepository.findByIdAndIsDeletedAndTenantId(1l,
                Constants.BOOLEAN_FALSE, 1l)).thenReturn(patient);
        when(patientTrackerService.getPatientTrackerByIdAndStatus(patientDetailDTO.getPatientTrackId(),
                1l, Constants.ENROLLED)).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        doNothing().when(mapper).map(patient, existingPatient);
        when(patientRepository.save(existingPatient)).thenReturn(existingPatient);
        when(mapper.map(existingPatient, PatientDetailDTO.class)).thenReturn(patientDetailDTO);

        //then
        PatientDetailDTO actualDetail = patientService.updatePatientDetails(patientDetailDTO);
        TestDataProvider.cleanUp();

        //given
        patientDetailDTO.setHeight(null);
        patientDetailDTO.setWeight(null);
        patientDetailDTO.setBmi(null);
        patientDetailDTO.setPhoneNumber(null);
        patientDetailDTO.setFirstName(null);
        patientDetailDTO.setLastName(null);
        patientDetailDTO.setGender(null);
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(patientRepository.findByIdAndIsDeletedAndTenantId(1l,
                Constants.BOOLEAN_FALSE, 1l)).thenReturn(patient);
        when(patientTrackerService.getPatientTrackerByIdAndStatus(patientDetailDTO.getPatientTrackId(),
                1l, Constants.ENROLLED)).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        doNothing().when(mapper).map(patient, existingPatient);
        when(patientRepository.save(existingPatient)).thenReturn(existingPatient);
        when(mapper.map(existingPatient, PatientDetailDTO.class)).thenReturn(patientDetailDTO);

        //then
        actualDetail = patientService.updatePatientDetails(patientDetailDTO);
        Assertions.assertEquals(patientDetailDTO.getId(), actualDetail.getId());
        Assertions.assertEquals(patientDetailDTO.getNationalId(), actualDetail.getNationalId());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("GetConfirmDiagnosisValues Test")
    void getConfirmDiagnosis() {
        //given
        List<String> diagnosisList = new ArrayList<>();
        List<String> overallDiagnosis = null;
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        DiagnosisDTO diagnosisDTO = TestDataProvider.getDiagnosisDTO();
        diagnosisDTO.setHtnDiagnosis(Constants.HYPERTENSION);
        diagnosisDTO.setSubstanceDisorderDiagnosis(Constants.SUBSTANCE_DISORDER_DIAGNOSIS);
        diagnosisDTO.setMentalHealthDiagnosis(Constants.MENTAL_HEALTH_DIAGNOSIS);
        diagnosisList.add(diagnosisDTO.getDiabetesDiagnosis());
        diagnosisList.add(diagnosisDTO.getHtnDiagnosis());
        diagnosisList.addAll(diagnosisDTO.getMentalHealthDiagnosis());
        diagnosisList.addAll(diagnosisDTO.getSubstanceDisorderDiagnosis());

        //then
        List<String> actualList = patientService.getConfirmDiagnosisValues(patientTracker, diagnosisDTO);
        Assertions.assertEquals(diagnosisList, actualList);
        Assertions.assertEquals(diagnosisList.size(), actualList.size());

        //given
        patientTracker.setConfirmDiagnosis(diagnosisList);
        overallDiagnosis = List.of(Constants.DIABETES, Constants.HYPERTENSION, Constants.ANXIETY,
                Constants.DEPRESSION, Constants.SUBSTANCE_DISORDER_ALCOHOL, Constants.SUBSTANCE_DISORDER_TOBACCO,
                Constants.DIABETES);

        //then
        actualList = patientService.getConfirmDiagnosisValues(patientTracker, diagnosisDTO);
        Assertions.assertEquals(overallDiagnosis, actualList);
        Assertions.assertEquals(overallDiagnosis.size(), actualList.size());

        //given
        patientTracker.setConfirmDiagnosis(null);
        diagnosisDTO.setDiabetesDiagnosis(null);
        diagnosisDTO.setHtnDiagnosis(null);
        diagnosisDTO.setMentalHealthDiagnosis(null);
        diagnosisDTO.setSubstanceDisorderDiagnosis(null);

        //then
        actualList = patientService.getConfirmDiagnosisValues(patientTracker, diagnosisDTO);
        Assertions.assertNull(actualList);

        //given
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES, Constants.HYPERTENSION, Constants.ANXIETY,
                Constants.DEPRESSION, Constants.LIQUOR, Constants.TOBACCO, Constants.DIABETES));

        //then
        actualList = patientService.getConfirmDiagnosisValues(patientTracker, diagnosisDTO);
        Assertions.assertNotNull(actualList);
    }

    @Test
    @DisplayName("RemovePatientWithNull Test")
    void removePatientWithNull() {
        //given
        PatientRequestDTO requestDTO = TestDataProvider.getPatientRequestDTO();
        Patient patient = TestDataProvider.getPatient();
        patient.setDeleted(Constants.BOOLEAN_TRUE);
        patient.setActive(Constants.BOOLEAN_FALSE);
        requestDTO.setDeleteReason(Constants.EMPTY);
        requestDTO.setDeleteOtherReason(Constants.EMPTY);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        TestDataProvider.init();

        //when
        TestDataProvider.getStaticMock();
        when(patientRepository.findByIdAndIsDeletedAndTenantId(patient.getId(),
                Constants.BOOLEAN_FALSE, 1l)).thenReturn(patient);
        when(patientTrackerService.getPatientTrackerByIdAndStatus(requestDTO.getPatientTrackId(),
                1l, Constants.ENROLLED)).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);

        when(bpLogRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(glucoseLogRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(redRiskNotificationRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(null);
        when(customizedModuleRepository.findBypatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(null);
        when(prescriptionRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(prescriptionHistoryRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(labTestRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(labTestResultRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(patientLifestyleRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(null);
        when(nutritionLifestyleRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(mentalHealthRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(medicalReviewRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(patientTransferRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(patientAssessmentRepository.findByPatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(patientVisitRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(comorbidityRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(complicationRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(medicationRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(diagnosisRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(medicalComplianceRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(pregnancyDetailsRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(pregnancyDetailsRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(symptomRepository.findBypatientTrackId(requestDTO.getPatientTrackId())).thenReturn(null);
        when(treatmentPlanRepository.findByPatientTrackId(requestDTO.getPatientTrackId()))
                .thenReturn(List.of());
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(patientRepository.save(patient)).thenReturn(patient);

        //then
        Patient actualPatient = patientService.removePatientDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(patient, actualPatient);
    }

    @Test
    void getConfirmDiagnosisValuesWithConditions () {
        //given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        DiagnosisDTO diagnosisDTO = new DiagnosisDTO();
        diagnosisDTO.setMentalHealthDiagnosis(List.of(Constants.NONE));
        diagnosisDTO.setSubstanceDisorderDiagnosis((List.of(Constants.NONE)));

        //then
        List<String> response = patientService.getConfirmDiagnosisValues(patientTracker , diagnosisDTO);
        Assertions.assertNull(response);
    }
}
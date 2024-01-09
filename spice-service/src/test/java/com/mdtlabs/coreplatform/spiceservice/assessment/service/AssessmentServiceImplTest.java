package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.spiceservice.assessment.service.impl.AssessmentServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.common.RiskLevelAlgorithm;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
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
import org.modelmapper.TypeToken;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.exception.Validation;
import com.mdtlabs.coreplatform.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.common.model.dto.fhir.FhirAssessmentRequestDto;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ComplianceDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyAncDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancySymptomsDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SymptomDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealthDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalCompliance;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTreatmentPlan;
import com.mdtlabs.coreplatform.common.model.entity.spice.RedRiskNotification;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.spice.SpiceUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.fhirconfig.FhirSqsConfig;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.MessageService;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientPregnancyDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.patientmedicalcompliance.service.PatientMedicalComplianceService;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.service.PatientSymptomService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 * AssessmentServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in AssessmentServiceImpl class.
 * </p>
 *
 * @author Jaganathan created on Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssessmentServiceImplTest {

    @InjectMocks()
    private AssessmentServiceImpl assessmentService;
    @Mock
    private AdminApiInterface adminApiInterface;
    @Mock
    private RiskAlgorithm riskAlgorithm;
    @Mock
    private PatientAssessmentRepository assessmentRepository;
    @Mock
    private PatientTrackerService patientTrackerService;
    @Mock
    private GlucoseLogService glucoseLogService;
    @Mock
    private BpLogService bpLogService;
    @Mock
    private PatientSymptomService patientSymptomService;
    @Mock
    private PatientMedicalComplianceService patientMedicalComplianceService;
    @Mock
    private NotificationApiInterface notificationApiInterface;
    @Mock
    private RedRiskNotificationRepository notificationRepository;
    @Mock
    private UserApiInterface userApiInterface;
    @Mock
    private ModelMapper mapper;
    @Mock
    private MentalHealthService mentalHealthService;
    @Mock
    private RiskLevelAlgorithm riskLevelAlgorithm;
    @Mock
    private PatientTreatmentPlanService treatmentPlanService;
    @Mock
    private CustomizedModulesService customizedModulesService;
    @Mock
    private MessageService messageService;
    @Mock
    private PatientPregnancyDetailsRepository pregnancyDetailsRepository;
    @Mock
    FhirSqsConfig fhirSqsConfig;



    private AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDto();
    private PatientTracker patientTracker = TestDataProvider.getPatientTracker();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fhirSqsConfig, "queueUrl", "https://sqs.ap-south-1.amazonaws.com/881532488544/Spice-Uat-FHIR-Queue.fifo");
        ReflectionTestUtils.setField(assessmentService, "enableFhir", true);

    }

    @Test
    @DisplayName("AssessmentDTO NullTest")
    void assessmentDTONullCheck() {
        assertThrows(BadRequestException.class, () -> assessmentService.createAssessment(null));
    }

    @Test
    @DisplayName("AssessmentDTO NullTest")
    void assessmentDTONullTest() {
        AssessmentDTO assessment = new AssessmentDTO();
        PatientTracker tracker = new PatientTracker();
        assessment.setPatientTrackId(1l);
        tracker.setAccountId(1l);
        when(patientTrackerService.getPatientTrackerById(assessment.getPatientTrackId())).thenReturn(tracker);
        assertThrows(Validation.class, () -> assessmentService.createAssessment(assessment));
    }

    @Test
    @DisplayName("AssessmentNotNull Test")
    void testAssessmentNotNull() {
        //given
        AssessmentDTO assessment = new AssessmentDTO();
        PatientTracker tracker = new PatientTracker();

        Assertions.assertNotNull(assessmentDTO);
        Assertions.assertEquals(UnitConstants.METRIC, assessmentDTO.getUnitMeasurement());
        Assertions.assertNotNull(assessmentDTO.getPatientTrackId());
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        PatientTracker response = patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId());
        Assertions.assertEquals(response.getPatientId(), patientTracker.getPatientId());
        Assertions.assertEquals(response.getId(), patientTracker.getId());
        Assertions.assertNull(assessment.getPatientTrackId());
        Assertions.assertNull(assessment.getBpLog());
        //given
        Assertions.assertNotNull(tracker);
        tracker.setCvdRiskLevel(assessmentDTO.getCvdRiskLevel());
        tracker.setCvdRiskScore(assessmentDTO.getCvdRiskScore());
        Assertions.assertNull(assessment.getGlucoseLog());
        Assertions.assertNull(assessment.getPhq4());
        when(patientTrackerService.addOrUpdatePatientTracker(tracker)).thenReturn(patientTracker);
        PatientTracker trackerResponse = patientTrackerService.addOrUpdatePatientTracker(tracker);
        Assertions.assertEquals(tracker.getCvdRiskLevel(), patientTracker.getCvdRiskLevel());
        Assertions.assertEquals(tracker.getCvdRiskScore(), trackerResponse.getCvdRiskScore());
    }

    @Test
    @DisplayName("CreateRedRiskNotification Test")
    void createRedRiskNotification() {
        RedRiskNotification notification = TestDataProvider.getRedRiskNotification();
        when(notificationRepository.save(notification)).thenReturn(notification);
        RedRiskNotification redRiskResponse = assessmentService.createRedRiskNotification(patientTracker,
                notification.getBpLogId(), notification.getGlucoseLogId(), notification.getAssessmentLogId());
        Assertions.assertEquals(notification, redRiskResponse);
        Assertions.assertEquals(notification.getStatus(), redRiskResponse.getStatus());
    }

    @Test
    @DisplayName("CreatePatientCompliances Test")
    void createCompliances() {
        List<ComplianceDTO> complianceDTOS = List.of(TestDataProvider.getComplianceDTO());
        List<PatientMedicalCompliance> patientMedicalCompliances = new ArrayList<>();
        when(patientMedicalComplianceService.addPatientMedicalCompliance(patientMedicalCompliances))
                .thenReturn(patientMedicalCompliances);
        List<PatientMedicalCompliance> medicalCompliances = patientMedicalComplianceService
                .addPatientMedicalCompliance(patientMedicalCompliances);
        List<PatientMedicalCompliance> response = assessmentService.createPatientCompliances(complianceDTOS,
                1l, 1l, 1l, 1l, 1l);
        Assertions.assertEquals(medicalCompliances.size(), patientMedicalCompliances.size());
        Assertions.assertEquals(response, medicalCompliances);
    }

    @Test
    @DisplayName("ConstructGlucoseLog Test")
    void constructGlucoseLog() {
        Assertions.assertNotNull(assessmentDTO);
        GlucoseLog glucoseLog = assessmentDTO.getGlucoseLog();
        GlucoseLog glucoseLogResponse = assessmentService.constructGlucoseLog(assessmentDTO);
        Assertions.assertEquals(glucoseLog, glucoseLogResponse);
    }

    @Test
    @DisplayName("ConstructBpLog Test")
    void constructBpLog() {
        Assertions.assertNotNull(assessmentDTO);
        BpLog bpLog = assessmentDTO.getBpLog();
        Assertions.assertNotNull(assessmentDTO.getUnitMeasurement());
        BpLog response = assessmentService.constructBpLog(assessmentDTO, assessmentDTO.getCvdRiskLevel());
        Assertions.assertEquals(bpLog, response);
        Assertions.assertEquals(bpLog.getUnitMeasurement(), assessmentDTO.getUnitMeasurement());
        Assertions.assertEquals(bpLog.getCvdRiskLevel(), assessmentDTO.getCvdRiskLevel());
        assessmentDTO.setUnitMeasurement(null);
        Assertions.assertNull(assessmentDTO.getUnitMeasurement());
        assessmentDTO.setUnitMeasurement(UnitConstants.METRIC);
        Assertions.assertEquals(bpLog.getUnitMeasurement(), assessmentDTO.getUnitMeasurement());
        Assertions.assertNotNull(bpLog.getBpTakenOn());
        bpLog.setBpTakenOn(null);
        Assertions.assertNull(bpLog.getBpTakenOn());
        bpLog.setBpTakenOn(new Date());
    }

    @Test
    @DisplayName("CalculateRiskLevel Test")
    void calculateRiskLevel() {
        String response = "No RiskLevel in Assessment";
        RiskAlgorithmDTO algorithmDTO = TestDataProvider.getRiskAlgorithmDto();
        algorithmDTO.setPatientTrackId(assessmentDTO.getPatientTrackId());
        Assertions.assertNotNull(assessmentDTO.getGlucoseLog());
        algorithmDTO.setGlucoseType(assessmentDTO.getGlucoseLog().getGlucoseType());
        algorithmDTO.setGlucoseValue(assessmentDTO.getGlucoseLog().getGlucoseValue());
        Assertions.assertNotNull(assessmentDTO.getBpLog());
        algorithmDTO.setAvgDiastolic(assessmentDTO.getBpLog().getAvgDiastolic());
        algorithmDTO.setAvgSystolic(assessmentDTO.getBpLog().getAvgSystolic());
        algorithmDTO.setIsPregnant(patientTracker.getIsPregnant());
        algorithmDTO.setRiskLevel(patientTracker.getRiskLevel());
        Assertions.assertNotNull(assessmentDTO.getSymptoms());
        algorithmDTO.setSymptoms(assessmentDTO.getSymptoms()
                .stream().map(SymptomDTO::getSymptomId).collect(Collectors.toSet()));
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(algorithmDTO)).thenReturn(response);
        String riskMessage = assessmentService.calculateRiskLevel(assessmentDTO, patientTracker);
        String actualResponse = riskAlgorithm.getRiskLevelInAssessmentDbm(algorithmDTO);
        Assertions.assertEquals(response, actualResponse);
    }

    @Test
    @DisplayName("CalculateRiskLevelWithNull Test")
    void calculateRiskLevelWithNullParam() {
        AssessmentDTO assessment = new AssessmentDTO();
        RiskAlgorithmDTO algorithmDTO = new RiskAlgorithmDTO();
        Assertions.assertNull(assessment.getGlucoseLog());
        Assertions.assertNotNull(patientTracker);
        algorithmDTO.setPatientTrackId(assessment.getPatientTrackId());
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(algorithmDTO)).thenReturn(null);
        String response = riskAlgorithm.getRiskLevelInAssessmentDbm(algorithmDTO);
        Assertions.assertEquals(null, response);
    }

    @Test
    @DisplayName("CreateAssessmentGlucoseLogWithNull Test")
    void createAssessmentGlucoseLogWithNull() {
        //given
        GlucoseLog glucoseLog = null;
        //when
        Assertions.assertThrows(DataNotFoundException.class,
                () -> assessmentService.createAssessmentGlucoseLog(glucoseLog));
    }

    @Test
    @DisplayName("CreateAssessmentGlucoseLog Test")
    void createAssessmentGlucoseLogTest() {

        //given
        TestDataProvider.init();
        patientTracker.setRiskLevel(Constants.CVD_RISK_LEVEL);
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        glucoseLog.setType(Constants.ASSESSMENT);
        GlucoseLog exisitingGlucoseLog = glucoseLog;
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        //when
        TestDataProvider.getStaticMock();
        when(glucoseLogService.findFirstByPatientTrackIdAndIsDeletedOrderByBgTakenOnDesc(glucoseLog.getPatientTrackId(),
                Constants.BOOLEAN_FALSE)).thenReturn(exisitingGlucoseLog);
        when(patientTrackerService.getPatientTrackerById(glucoseLog.getPatientTrackId())).thenReturn(patientTracker);
        when(glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(glucoseLog);
        when(assessmentRepository.save(new PatientAssessment(null, glucoseLog.getId(), Constants.ASSESSMENT,
                glucoseLog.getTenantId(), glucoseLog.getPatientTrackId(), glucoseLog.getAssessmentTenantId(), null))).thenReturn(assessment);
        //then
        GlucoseLog actualGlucoseLog = assessmentService.createAssessmentGlucoseLog(glucoseLog);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(glucoseLog, actualGlucoseLog);
        Assertions.assertEquals(glucoseLog.getGlucoseLogId(), actualGlucoseLog.getGlucoseLogId());
        //given
        TestDataProvider.init();
        glucoseLog.setBgTakenOn(new Date(28 / 02 / 23));
        exisitingGlucoseLog.setBgTakenOn(new Date());
        glucoseLog.setOldRecord(Constants.BOOLEAN_TRUE);
        //when
        TestDataProvider.getStaticMock();
        when(glucoseLogService.findFirstByPatientTrackIdAndIsDeletedOrderByBgTakenOnDesc(glucoseLog.getPatientTrackId(),
                Constants.BOOLEAN_FALSE)).thenReturn(exisitingGlucoseLog);
        when(assessmentRepository.save(assessment)).thenReturn(assessment);
        when(glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(glucoseLog);
        when(glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(glucoseLog);
        //then
        actualGlucoseLog = assessmentService.createAssessmentGlucoseLog(glucoseLog);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(glucoseLog, actualGlucoseLog);
        Assertions.assertEquals(glucoseLog.getGlucoseLogId(), actualGlucoseLog.getGlucoseLogId());
    }

    @Test
    @DisplayName("AddRedRiskNotification Test")
    void addRedRiskNotification() {
        //given
        List<SmsDTO> smsDTOS = List.of(TestDataProvider.getSmsDTO());
        List<UserResponseDTO> users = List.of(TestDataProvider.getUserResponseDTO());
        SMSTemplate smsTemplate = TestDataProvider.getSmsTemplate();
        ResponseEntity<SMSTemplate> smsResponseEntity = new ResponseEntity<>(smsTemplate, HttpStatus.OK);
        Long bpLogId = 1l;
        Long assessmentId = 1l;
        Long glucoseId = 1l;
        ResponseEntity<List<UserResponseDTO>> responseEntity = new ResponseEntity<>(users, HttpStatus.OK);
        FhirAssessmentRequestDto fhirAssessmentRequestDto = new FhirAssessmentRequestDto();
        TestDataProvider.init();
        patientTracker.setRedRiskPatient(Constants.BOOLEAN_TRUE);
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
        //when
        when(notificationRepository.save(redRiskNotification)).thenReturn(redRiskNotification);
        TestDataProvider.getStaticMock();
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT,
                1l, Constants.ROLE_RED_RISK_USER)).thenReturn(responseEntity);
        when(notificationApiInterface.getSmsTemplateValues(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), Constants.TEMPLATE_TYPE_RED_RISK)).thenReturn(smsResponseEntity);
        when(notificationApiInterface.saveOutBoundSms(Constants.AUTH_TOKEN_SUBJECT,
                1l, smsDTOS)).thenReturn("");
        //then
        assessmentService.addRedRiskNotification(patientTracker, bpLogId, glucoseId, assessmentId, fhirAssessmentRequestDto);
        Assertions.assertNotNull(patientTracker);
        Assertions.assertNotNull(redRiskNotification);
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("CreatePatientSymptoms Test")
    void createPatientSymptoms() {
        //given
        PatientSymptom patientSymptom = TestDataProvider.getPatientSymptom();
        patientSymptom.setAssessmentTenantId(1l);
        patientSymptom.setBpLogId(1l);
        List<PatientSymptom> patientSymptomList = List.of(patientSymptom);
        SymptomDTO symptomDTO = TestDataProvider.getSymptomDTO();
        List<SymptomDTO> symptomDTOS = List.of(symptomDTO);
        Long bpLogId = 1l;
        Long glucoseLogId = 1l;
        Long assessmentId = 1l;
        Long patientTrackId = 1l;
        Long assessmentTenantId  = 1l;
        //when
        when(patientSymptomService.addPatientSymptoms(patientSymptomList)).thenReturn(patientSymptomList);
        //then
        List<PatientSymptom> actualList = assessmentService.createPatientSymptoms(symptomDTOS,
                bpLogId, glucoseLogId, patientTrackId, assessmentId, assessmentTenantId, assessmentTenantId);
        Assertions.assertEquals(patientSymptomList, actualList);
        //given
        symptomDTO.setType(Constants.HYPERTENSION);
        patientSymptomList.get(0).setType(Constants.HYPERTENSION);
        patientSymptomList.get(0).setBpLogId(1l);
        patientSymptomList.get(0).setGlucoseLogId(null);

        //when
        when(patientSymptomService.addPatientSymptoms(patientSymptomList)).thenReturn(patientSymptomList);
        //then
        actualList = assessmentService.createPatientSymptoms(symptomDTOS,
                bpLogId, glucoseLogId, patientTrackId, assessmentId, assessmentTenantId, assessmentTenantId);
        Assertions.assertEquals(patientSymptomList, actualList);
        //given
        symptomDTO.setType(Constants.OTHER);
        patientSymptomList.get(0).setType(Constants.OTHER);
        patientSymptomList.get(0).setBpLogId(1l);
        patientSymptomList.get(0).setGlucoseLogId(null);

        //when
        when(patientSymptomService.addPatientSymptoms(patientSymptomList)).thenReturn(patientSymptomList);
        //then
        actualList = assessmentService.createPatientSymptoms(symptomDTOS,
                bpLogId, glucoseLogId, patientTrackId, assessmentId, assessmentTenantId, assessmentTenantId);
        Assertions.assertEquals(patientSymptomList, actualList);
    }

    @Test
    @DisplayName("ConstructPatientTracker Test")
    void constructPatientTrackerTest() {
        //given
        PatientTracker actualTracker = assessmentService.constructPatientTracker(patientTracker, assessmentDTO);
        Assertions.assertEquals(patientTracker, actualTracker);
        assessmentDTO.setPhq4(TestDataProvider.getMentalHealth());
        //then
        actualTracker = assessmentService.constructPatientTracker(patientTracker, assessmentDTO);
        Assertions.assertEquals(patientTracker, actualTracker);
        //given
        assessmentDTO.setBpLog(null);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setPhq4(null);
        patientTracker.setCvdRiskScore(assessmentDTO.getCvdRiskScore());
        patientTracker.setCvdRiskLevel(assessmentDTO.getCvdRiskLevel());
        //then
        actualTracker = assessmentService.constructPatientTracker(patientTracker, assessmentDTO);
        Assertions.assertEquals(patientTracker, actualTracker);

    }

    @Test
    @DisplayName("CreateAssessmentBpLogNullCheck Test")
    void createAssessmentBpLogTest() {
        //given
        BpLog bpLog = null;
        //when
        Assertions.assertThrows(BadRequestException.class,
                () -> assessmentService.createAssessmentBpLog(bpLog));
    }

    @Test
    @DisplayName("CreateAssessmentWithBpLogTrackIdNull Test")
    void createAssessmentWithBpLogTrackIdNull() {
        //given
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setPatientTrackId(null);
        //when
        Assertions.assertThrows(DataNotFoundException.class,
                () -> assessmentService.createAssessmentBpLog(bpLog));
    }

    @ParameterizedTest
    @DisplayName("CreateAssessmentWithBpLogVales Test")
    @CsvSource({",  ,  ", ",  , false", ",  , true", "1,  ,  ", ", 1, ", "1,  , true", ", 1, true", "1, 1, "})
    void createAssessmentWithBpLogVales(Integer avgDiastolic, Integer avgSystolic, Boolean isRegularSomker) {
        //given
        BpLog bpLog = new BpLog();
        bpLog.setAvgDiastolic(avgDiastolic);
        bpLog.setAvgSystolic(avgSystolic);
        bpLog.setIsRegularSmoker(isRegularSomker);
        //when
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> assessmentService.createAssessmentBpLog(bpLog));
    }

    @Test
    @DisplayName("CreateAssessmentBpLog Test")
    void createAssessmentBpLog() {
        //given
        BpLog bpLog = TestDataProvider.getBpLog();
        patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setInitialReview(Constants.BOOLEAN_TRUE);
        patientTracker.setRedRiskPatient(Constants.BOOLEAN_FALSE);
        //when
        when(bpLogService.findFirstByPatientTrackIdAndIsDeletedOrderByBpTakenOnDesc(bpLog.getPatientTrackId(),
                Constants.BOOLEAN_FALSE)).thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(bpLog.getPatientTrackId())).thenReturn(patientTracker);
        when(bpLogService.addBpLog(bpLog, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(bpLog);
        //then
        BpLog actualBplog = assessmentService.createAssessmentBpLog(bpLog);
        Assertions.assertEquals(bpLog, actualBplog);
        Assertions.assertEquals(bpLog.getPatientTrackId(), actualBplog.getPatientTrackId());
        //given
        BpLog existingBpLog = null;
        patientTracker.setPatientStatus(Constants.ASSESSMENT);
        patientTracker.setInitialReview(Constants.BOOLEAN_FALSE);
        patientTracker.setRedRiskPatient(Constants.BOOLEAN_FALSE);
        //when
        when(bpLogService.findFirstByPatientTrackIdAndIsDeletedOrderByBpTakenOnDesc(bpLog.getPatientTrackId(),
                Constants.BOOLEAN_FALSE)).thenReturn(existingBpLog);
        when(patientTrackerService.getPatientTrackerById(bpLog.getPatientTrackId())).thenReturn(patientTracker);
        when(bpLogService.addBpLog(bpLog, Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(bpLog);
        //then
        actualBplog = assessmentService.createAssessmentBpLog(bpLog);
        Assertions.assertEquals(bpLog, actualBplog);
    }

    @Test
    @DisplayName("CreateAssessmentWithPatientTrackNUll Test")
    void createAssessmentWithPatientTrackNull() {
        //given
        BpLog bpLog = TestDataProvider.getBpLog();
        patientTracker = null;
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        //then
        Assertions.assertThrows(DataNotFoundException.class,
                () -> assessmentService.createAssessment(assessmentDTO));
        spiceUtil.close();
    }

    @Test
    @DisplayName("CreateAssessment Test")
    void createAssessment() {
        //given
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setId(1L);
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        List<UserResponseDTO> users = List.of(TestDataProvider.getUserResponseDTO());
        bpLog.setCvdRiskLevel(Constants.CVD_RISK_MEDIUM);
        bpLog.setCvdRiskScore(Constants.TWO);
        bpLog.setLatest(Constants.BOOLEAN_TRUE);
        bpLog.setIsRegularSmoker(Constants.BOOLEAN_FALSE);
        bpLog.setType(Constants.ASSESSMENT);
        bpLog.setRiskLevel(Constants.HIGH);
        bpLog.setUnitMeasurement(UnitConstants.IMPERIAL);
        bpLog.setBpTakenOn(new Date());
        patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setRiskLevel(Constants.HIGH);
        patientTracker.setLastName("testName");
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(glucoseLog);
        assessmentDTO.setPhq4(mentalHealth);
        patientTracker.setAccountId(1l);
        assessmentDTO.setAccountId(1l);
        Site site = TestDataProvider.getSite();
        TestDataProvider.init();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        ResponseEntity<List<UserResponseDTO>> responseEntity = new ResponseEntity<>(users, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
//        List<UserResponseDTO> users = List.of(TestDataProvider.getUserResponseDTO());
        ResponseEntity<List<UserResponseDTO>> userResponse = new ResponseEntity<>(users, HttpStatus.OK);
        ResponseEntity<SMSTemplate> smsTemplate = new ResponseEntity<>(TestDataProvider.getSmsTemplate(), HttpStatus.OK);
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(glucoseLogService.addGlucoseLog(glucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(glucoseLog);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT,
                1l, Constants.ROLE_RED_RISK_USER)).thenReturn(responseEntity);
        when(assessmentRepository.save(new PatientAssessment(1l, 1l,
                Constants.ASSESSMENT, assessmentDTO.getTenantId(),
                assessmentDTO.getPatientTrackId(), 1l, 1l))).thenReturn(assessment);
        when(mapper.map(assessmentDTO.getPhq4(), new TypeToken<MentalHealth>() {
        }.getType())).thenReturn(mentalHealth);
        doNothing().when(mentalHealthService).setPhq4Score(mentalHealth);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        glucoseLog = assessmentService.constructGlucoseLog(assessmentDTO);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT, 1l, Constants.ROLE_RED_RISK_USER)).thenReturn(userResponse);
        when(notificationApiInterface.getSmsTemplateValues(Constants.AUTH_TOKEN_SUBJECT, TestConstants.ONE,
                Constants.TEMPLATE_TYPE_RED_RISK)).thenReturn(smsTemplate);
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
    }

//    @Test
    @DisplayName("CreateAssessmentForRedRiskPatient Test")
    void createAssessmentForRedRiskPatient() {
        //given
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        responseDTO.getPatientDetails().setPatientStatus(Constants.ENROLLED);
        responseDTO.setRiskMessage("Take your prescribed medication and come back in 3 days for a BP recheck. Your doctor may ask you to come for medical review");
        patientTracker.setRedRiskPatient(Constants.BOOLEAN_FALSE);
        patientTracker.setInitialReview(Constants.BOOLEAN_TRUE);
        patientTracker.setLastName("testName");
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        RiskAlgorithmDTO riskAlgorithmDTO = TestDataProvider.getRiskAlgorithmDto();
        BpLog bpLog = TestDataProvider.getBpLog();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(glucoseLog);
        assessmentDTO.setPhq4(mentalHealth);
        assessmentDTO.setProvisionalDiagnosis(List.of(Constants.PROVISIONALDIAGNOSIS));
        assessmentDTO.setCustomizedWorkflows(List.of(Map.of("CustomizedModule", TestDataProvider.getCustomizedModule())));
        assessmentDTO.setCompliances(List.of(TestDataProvider.getComplianceDTO()));
        patientTracker.setAccountId(1l);
        assessmentDTO.setAccountId(1l);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        Site site = TestDataProvider.getSite();
        TestDataProvider.init();
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        Message message = new Message();
        message.setCategory(Constants.MODERATE);
        message.setId(1L);
        Map<String, Map<Long, String>> cultureMap = new HashMap<>();
        Map<Long, String> messageMap = new HashMap<>();
        messageMap.put(1L, Constants.DATA);
        cultureMap.put(Constants.CULTURE_VALUE_MESSAGE, messageMap);
        Constants.CULTURE_VALUES_MAP = Map.of(1L, cultureMap);
        Constants.MESSAGES = List.of(message);
        //when
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(riskAlgorithmDTO)).thenReturn(Constants.HIGH);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(bpLog);
        GlucoseLog constructGlucoseLog = assessmentService.constructGlucoseLog(assessmentDTO);
        when(glucoseLogService.addGlucoseLog(constructGlucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(glucoseLog);
        when(assessmentRepository.save(new PatientAssessment(bpLog.getId(), null,
                Constants.ASSESSMENT, assessmentDTO.getTenantId(),
                assessmentDTO.getPatientTrackId(), 1l, 1l))).thenReturn(assessment);
        when(mapper.map(assessmentDTO.getPhq4(), new TypeToken<MentalHealth>() {
        }.getType())).thenReturn(mentalHealth);
        doNothing().when(mentalHealthService).setPhq4Score(mentalHealth);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(patientTracker.getId())).thenReturn(null);
        doNothing().when(customizedModulesService).createCustomizedModules(assessmentDTO.getCustomizedWorkflows(),
                Constants.WORKFLOW_ASSESSMENT, patientTracker.getId());
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        responseDTO.setConfirmDiagnosis(patientTracker.getConfirmDiagnosis());
        when(messageService.getMessages()).thenReturn(List.of(message));

        //then
        AssessmentResponseDTO actualResponse = assessmentService.createAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getPatientStatus(),
                actualResponse.getPatientDetails().getPatientStatus());
        Assertions.assertEquals(responseDTO.getConfirmDiagnosis(), actualResponse.getConfirmDiagnosis());
        Assertions.assertEquals(responseDTO.getRiskLevel(), actualResponse.getRiskLevel());
    }

    @Test
    @DisplayName("CreateAssessmentWithNeagtive Test")
    void createAssessmentWithNegative() {
        //given
        Long assessmentLogId = 1l;
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        responseDTO.getPatientDetails().setPatientStatus(Constants.SCREENED);
        responseDTO.setRiskLevel(Constants.LOW);
        responseDTO.setRiskMessage(Constants.EMPTY);
        patientTracker.setRedRiskPatient(Constants.BOOLEAN_FALSE);
        patientTracker.setInitialReview(Constants.BOOLEAN_TRUE);
        patientTracker.setPatientStatus(Constants.SCREENED);
        patientTracker.setLastName("testName");
        patientTracker.setRiskLevel(Constants.LOW);
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        glucoseLog.setHba1c(12.2d);
        RiskAlgorithmDTO riskAlgorithmDTO = TestDataProvider.getRiskAlgorithmDto();
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setType(Constants.ASSESSMENT);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        Site site = TestDataProvider.getSite();
        TestDataProvider.init();
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        patientTracker.setAccountId(1l);
        assessmentDTO.setAccountId(1l);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(riskAlgorithmDTO)).thenReturn(Constants.HIGH);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(bpLog);
        GlucoseLog constructGlucoseLog = assessmentService.constructGlucoseLog(assessmentDTO);
        when(glucoseLogService.addGlucoseLog(constructGlucoseLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(glucoseLog);
        when(assessmentRepository.save(new PatientAssessment(bpLog.getId(), null,
                Constants.ASSESSMENT, assessmentDTO.getTenantId(),
                assessmentDTO.getPatientTrackId(), 1l, 1l))).thenReturn(assessment);
        when(mapper.map(assessmentDTO.getPhq4(), new TypeToken<MentalHealth>() {
        }.getType())).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(patientTracker.getId())).thenReturn(null);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        responseDTO.setConfirmDiagnosis(patientTracker.getConfirmDiagnosis());
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);

        //then
        AssessmentResponseDTO actualResponse = assessmentService.createAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getPatientStatus(),
                actualResponse.getPatientDetails().getPatientStatus());
        Assertions.assertEquals(responseDTO.getConfirmDiagnosis(), actualResponse.getConfirmDiagnosis());
        Assertions.assertEquals(responseDTO.getRiskMessage(), actualResponse.getRiskMessage());
    }

    @Test
    void createAssessmentWithMentalHealth() {
        //given
        TestDataProvider.init();
        BpLog bpLog = TestDataProvider.getBpLog();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        patientTracker = TestDataProvider.getPatientTracker();
        MentalHealth phq4 = TestDataProvider.getPhq4();
        MentalHealth phq9 = TestDataProvider.getPhq9();
        MentalHealth gad7 = TestDataProvider.getGad7();
        patientTracker.setRiskLevel(Constants.MODERATE);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        MentalHealth mentalHealth = new MentalHealth();
        mentalHealth.setPhq4RiskLevel(phq4.getPhq4RiskLevel());
        mentalHealth.setPhq4Score(phq4.getPhq4Score());
        mentalHealth.setPhq4MentalHealth(phq4.getPhq4MentalHealth());
        mentalHealth.setPhq9Score(phq9.getPhq9Score());
        mentalHealth.setPhq9RiskLevel(phq9.getPhq9RiskLevel());
        mentalHealth.setPhq9MentalHealth(phq9.getPhq9MentalHealth());
        mentalHealth.setGad7Score(gad7.getGad7Score());
        mentalHealth.setGad7RiskLevel(gad7.getGad7RiskLevel());
        mentalHealth.setGad7MentalHealth(gad7.getGad7MentalHealth());
        mentalHealth.setPatientTrackId(1l);
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setPhq4(phq4);
        assessmentDTO.setPhq9(phq9);
        assessmentDTO.setGad7(gad7);
        patientTracker.setAccountId(1l);
        assessmentDTO.setAccountId(1l);
        Site site = TestDataProvider.getSite();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(riskLevelAlgorithm.calculatePhq9RiskLevel(mentalHealth.getPhq9Score())).thenReturn(phq9.getPhq9RiskLevel());
        when(riskLevelAlgorithm.calculateGad7RiskLevel(mentalHealth.getGad7Score())).thenReturn(gad7.getGad7RiskLevel());
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
        Assertions.assertEquals(phq4.getPhq4Score(), response.getPhq4().getPhq4Score());
        Assertions.assertEquals(phq4.getPhq4RiskLevel(), response.getPhq4().getPhq4RiskLevel());
        Assertions.assertEquals(phq9.getPhq9Score(), response.getPhq9().getPhq9Score());
        Assertions.assertEquals(phq9.getPhq9RiskLevel(), response.getPhq9().getPhq9RiskLevel());
        Assertions.assertEquals(gad7.getGad7Score(), response.getGad7().getGad7Score());
        Assertions.assertEquals(gad7.getGad7RiskLevel(), response.getGad7().getGad7RiskLevel());
    }

    @Test
    void createAssessmentWithPhq4MentalHealth() {
        //given
        TestDataProvider.init();
        BpLog bpLog = TestDataProvider.getBpLog();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setAccountId(1l);
        MentalHealth phq4 = TestDataProvider.getPhq4();
        patientTracker.setRiskLevel(Constants.MODERATE);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        MentalHealth mentalHealth = new MentalHealth();
        mentalHealth.setPhq4RiskLevel(phq4.getPhq4RiskLevel());
        mentalHealth.setPhq4Score(phq4.getPhq4Score());
        mentalHealth.setPhq4MentalHealth(phq4.getPhq4MentalHealth());
        mentalHealth.setPatientTrackId(1l);
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setPhq4(phq4);
        assessmentDTO.setAccountId(1l);
        Site site = TestDataProvider.getSite();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
        Assertions.assertEquals(phq4.getPhq4Score(), response.getPhq4().getPhq4Score());
        Assertions.assertEquals(phq4.getPhq4RiskLevel(), response.getPhq4().getPhq4RiskLevel());
    }

    @Test
    void createAssessmentWithPhq9MentalHealth() {
        //given
        TestDataProvider.init();
        BpLog bpLog = TestDataProvider.getBpLog();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        patientTracker = TestDataProvider.getPatientTracker();
        MentalHealth phq9 = TestDataProvider.getPhq9();
        patientTracker.setRiskLevel(Constants.MODERATE);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        MentalHealth mentalHealth = new MentalHealth();
        mentalHealth.setPhq9Score(phq9.getPhq9Score());
        mentalHealth.setPhq9RiskLevel(phq9.getPhq9RiskLevel());
        mentalHealth.setPhq9MentalHealth(phq9.getPhq9MentalHealth());
        mentalHealth.setPatientTrackId(1l);
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setPhq9(phq9);
        patientTracker.setAccountId(1l);
        assessmentDTO.setAccountId(1l);
        Site site = TestDataProvider.getSite();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(riskLevelAlgorithm.calculatePhq9RiskLevel(mentalHealth.getPhq9Score())).thenReturn(phq9.getPhq9RiskLevel());
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
        Assertions.assertEquals(phq9.getPhq9Score(), response.getPhq9().getPhq9Score());
        Assertions.assertEquals(phq9.getPhq9RiskLevel(), response.getPhq9().getPhq9RiskLevel());
    }

    @Test
    void createAssessmentWithGad7MentalHealth() {
        //given
        TestDataProvider.init();
        BpLog bpLog = TestDataProvider.getBpLog();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        patientTracker = TestDataProvider.getPatientTracker();
        MentalHealth gad7 = TestDataProvider.getGad7();
        patientTracker.setRiskLevel(Constants.MODERATE);
        patientTracker.setAccountId(1l);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        MentalHealth mentalHealth = new MentalHealth();
        mentalHealth.setId(1L);
        mentalHealth.setGad7Score(gad7.getGad7Score());
        mentalHealth.setGad7RiskLevel(gad7.getGad7RiskLevel());
        mentalHealth.setGad7MentalHealth(gad7.getGad7MentalHealth());
        mentalHealth.setPatientTrackId(patientTracker.getId());
        mentalHealth.setTenantId(4L);
        mentalHealth.setLatest(Boolean.TRUE);
        mentalHealth.setAssessmentDate(new Date());
//        mentalHealth.setPatientTrackId(1l);
//        mentalHealth.setLatest(Boolean.TRUE);
        MentalHealth newMentalHealth = mentalHealth;
//        mentalHealth.setId(1L);
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setGad7(gad7);
        assessmentDTO.setAccountId(1L);
        Site site = TestDataProvider.getSite();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        when(riskLevelAlgorithm.calculateGad7RiskLevel(mentalHealth.getGad7Score())).thenReturn(Constants.NORMAL);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
        Assertions.assertEquals(gad7.getGad7Score(), response.getGad7().getGad7Score());
        Assertions.assertEquals(gad7.getGad7RiskLevel(), response.getGad7().getGad7RiskLevel());
    }

    @Test
    void createAssessmentWithoutMentalHealth() {
        //given
        TestDataProvider.init();
        BpLog bpLog = TestDataProvider.getBpLog();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setAccountId(1l);
        patientTracker.setRiskLevel(Constants.MODERATE);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setPhq4(null);
        assessmentDTO.setPhq9(null);
        assessmentDTO.setGad7(null);
        assessmentDTO.setAccountId(patientTracker.getAccountId());
        Site site = TestDataProvider.getSite();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
        Assertions.assertEquals(null, response.getPhq4());
        Assertions.assertEquals(null, response.getPhq9());
        Assertions.assertEquals(null, response.getGad7());
    }

    @Test
    void createAssessmentWithPartialEmptyMentalHealth() {
        //given
        BpLog bpLog = TestDataProvider.getBpLog();
        PatientTreatmentPlan treatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setRiskLevel(Constants.MODERATE);
        patientTracker.setOperatingUnitId(1l);
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        AssessmentResponseDTO responseDTO = TestDataProvider.getAssessmentResponseDto();
        assessmentDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        assessmentDTO.setBpLog(bpLog);
        patientTracker.setAccountId(1l);
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setPhq4(new MentalHealth());
        assessmentDTO.setPhq9(new MentalHealth());
        assessmentDTO.setGad7(new MentalHealth());
        Site site = TestDataProvider.getSite();
        TestDataProvider.init();
        MockedStatic<SpiceUtil> spiceUtil = mockStatic(SpiceUtil.class);
        ResponseEntity<Site> siteResponse = new ResponseEntity<>(site, HttpStatus.OK);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        //when
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(assessmentDTO.getBpLog(), assessmentDTO.getUnitMeasurement()))
                .thenReturn(bpLog);
        when(patientTrackerService.getPatientTrackerById(assessmentDTO.getPatientTrackId())).thenReturn(patientTracker);
        spiceUtil.when(() -> SpiceUtil.convertBpLogUnits(bpLog, UnitConstants.METRIC)).thenReturn(bpLog);
        BpLog constructBpLog = assessmentService.constructBpLog(assessmentDTO, Constants.CVD_RISK_MEDIUM);
        when(bpLogService.addBpLog(constructBpLog, Constants.BOOLEAN_FALSE, Constants.BOOLEAN_FALSE)).thenReturn(constructBpLog);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        TestDataProvider.getStaticMock();
        when(adminApiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1l))
                .thenReturn(siteResponse);
        when(treatmentPlanService.getPatientTreatmentPlan(assessmentDTO.getPatientTrackId())).thenReturn(treatmentPlan);

        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        //then
        AssessmentResponseDTO response = assessmentService.createAssessment(assessmentDTO);
        spiceUtil.close();
        TestDataProvider.cleanUp();
        Assertions.assertEquals(responseDTO.getPatientDetails().getId(), response.getPatientDetails().getId());
        Assertions.assertEquals(null, response.getPhq4());
        Assertions.assertEquals(null, response.getPhq9());
        Assertions.assertEquals(null, response.getGad7());
    }

    @Test
    void createOfflineAssessment() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(null);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithAssessmentNull() {
        // given
        TestDataProvider.init();

        // when
        TestDataProvider.getStaticMock();

        // then
        Assertions.assertThrows(BadRequestException.class,
                () -> assessmentService.createOfflineAssessment(null));
        TestDataProvider.cleanUp();
    }

    @Test
    void createOfflineAssessmentWithPatientStatusEnrolled() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(Constants.ENROLLED);
        patientTracker.setInitialReview(true);
        patientTracker.setRedRiskPatient(false);
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(null);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithBpLogMeasurement() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(UnitConstants.IMPERIAL);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        Map<String, String> assessmentLocation = new HashMap<String, String>();
        assessmentLocation.put(Constants.ASSESSMENT_TYPE, TestConstants.TYPE);
        assessmentLocation.put(Constants.ASSESSMENT_CATEGORY, TestConstants.CATEGORY);
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);
        assessmentDTO.setAssessmentLocation(assessmentLocation);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(null);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithPregnancySymptoms() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        PregnancyAncDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncDTO();
        PatientSymptom patientSymptom = TestDataProvider.getPatientSymptom();
        List<PatientSymptom> patientSymptoms = List.of(patientSymptom);
        PregnancySymptomsDTO pregnancySymptomsDTO = TestDataProvider.getPregnancySymptomsDTO();
        pregnancySymptomsDTO.setName(Constants.OTHER);
        List<PregnancySymptomsDTO> pregnancySymptomsDTOs = List.of(pregnancySymptomsDTO);
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        pregnancyAncDTO.setPregnancySymptoms(pregnancySymptomsDTOs);
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(pregnancyAncDTO);
        assessmentDTO.setCustomizedWorkflows(null);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(patientSymptomService.addPatientSymptoms(anyList())).thenReturn(patientSymptoms);
        when(pregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(anyLong(), anyBoolean(),
                anyBoolean())).thenReturn(pregnancyDetails);
        when(pregnancyDetailsRepository.save(any(PatientPregnancyDetails.class))).thenReturn(pregnancyDetails);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(null);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithPhq4() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        MentalHealthDetails mentalHealthDetails = new MentalHealthDetails();
        mentalHealthDetails.setAnswerId(1l);
        mentalHealth.setPhq4MentalHealth(List.of(mentalHealthDetails));
        mentalHealth.setAssessmentDate(new Date("11/07/2022"));
        mentalHealth.setPhq4Score(22);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setLastLoggedDate(new Date("11/07/2021"));
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);
        assessmentDTO.setPhq4(mentalHealth);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(mentalHealth);
        doNothing().when(mentalHealthService).setPhq4Score(any(MentalHealth.class));
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), anyBoolean()))
                .thenReturn(mentalHealth);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(mentalHealth.getPhq4Score(), assessmentResponseDTO.getPhq4().getPhq4Score());
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithPhq9() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        MentalHealthDetails mentalHealthDetails = new MentalHealthDetails();
        mentalHealthDetails.setAnswerId(1l);
        mentalHealth.setPhq9MentalHealth(List.of(mentalHealthDetails));
        mentalHealth.setAssessmentDate(new Date("11/07/2022"));
        mentalHealth.setPhq9Score(22);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setLastLoggedDate(new Date("11/07/2021"));
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);
        assessmentDTO.setPhq9(mentalHealth);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(mentalHealth);
        doNothing().when(mentalHealthService).setPhq4Score(any(MentalHealth.class));
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), anyBoolean()))
                .thenReturn(mentalHealth);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(mentalHealth.getPhq9Score(), assessmentResponseDTO.getPhq9().getPhq9Score());
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithGad7() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        MentalHealthDetails mentalHealthDetails = new MentalHealthDetails();
        mentalHealthDetails.setAnswerId(1l);
        mentalHealth.setGad7MentalHealth(List.of(mentalHealthDetails));
        mentalHealth.setAssessmentDate(new Date("11/07/2022"));
        mentalHealth.setGad7Score(22);
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setLastLoggedDate(new Date("11/07/2021"));
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(null);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);
        assessmentDTO.setGad7(mentalHealth);

        // when
        TestDataProvider.getStaticMock();
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(mentalHealth);
        doNothing().when(mentalHealthService).setPhq4Score(any(MentalHealth.class));
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), anyBoolean()))
                .thenReturn(mentalHealth);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(mentalHealth.getGad7Score(), assessmentResponseDTO.getGad7().getGad7Score());
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }

    @Test
    void createOfflineAssessmentWithGlucoseLog() {
        // given
        TestDataProvider.init();
        patientTracker.setAccountId(1l);
        patientTracker.setPatientStatus(null);
        patientTracker.setConfirmDiagnosis(List.of(Constants.DIABETES));
        BpLog bpLog = TestDataProvider.getBpLog();
        bpLog.setAssessmentCategory(TestConstants.CATEGORY);
        bpLog.setAssessmentType(TestConstants.TYPE);
        bpLog.setUnitMeasurement(null);
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        glucoseLog.setBgTakenOn(new Date("11/07/2022"));
        GlucoseLog oldGlucoseLog = TestDataProvider.getGlucoseLog();
        oldGlucoseLog.setBgTakenOn(new Date("11/07/2021"));
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        PatientTreatmentPlan patientTreatmentPlan = TestDataProvider.getPatientTreatmentPlan();
        assessmentDTO.setAccountId(1l);
        assessmentDTO.setUnitMeasurement(null);
        assessmentDTO.setBpLog(bpLog);
        assessmentDTO.setGlucoseLog(glucoseLog);
        assessmentDTO.setCompliances(null);
        assessmentDTO.setSymptoms(null);
        assessmentDTO.setPregnancyAnc(null);
        assessmentDTO.setCustomizedWorkflows(null);

        // when
        TestDataProvider.getStaticMock();
        when(CommonUtil.isGlucoseLogGiven(assessmentDTO.getGlucoseLog())).thenReturn(true);
        when(patientTrackerService.getPatientTrackerById(anyLong())).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(any(PatientTracker.class))).thenReturn(patientTracker);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any())).thenReturn(Constants.MODERATE);
        when(bpLogService.addBpLog(any(BpLog.class), anyBoolean(), anyBoolean())).thenReturn(bpLog);
        when(glucoseLogService.getGlucoseLogByPatientTrackIdAndIsLatest(anyLong(), anyBoolean()))
                .thenReturn(oldGlucoseLog);
        when(glucoseLogService.addGlucoseLog(any(GlucoseLog.class), anyBoolean(), anyBoolean()))
                .thenReturn(glucoseLog);
        when(mentalHealthService.findByPatientTrackIdAndIsDeletedAndIsLatest(anyLong(), anyBoolean(), anyBoolean()))
                .thenReturn(null);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(treatmentPlanService.getPatientTreatmentPlan(anyLong())).thenReturn(patientTreatmentPlan);

        // then
        AssessmentResponseDTO assessmentResponseDTO = assessmentService.createOfflineAssessment(assessmentDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(assessmentResponseDTO);
        Assertions.assertEquals(glucoseLog.getGlucoseValue(), assessmentResponseDTO.getGlucoseLog().getGlucoseValue());
        Assertions.assertEquals(patientTracker.getConfirmDiagnosis(), assessmentResponseDTO.getConfirmDiagnosis());
    }
}

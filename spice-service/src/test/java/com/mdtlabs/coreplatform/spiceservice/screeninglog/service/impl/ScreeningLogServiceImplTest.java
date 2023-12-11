package com.mdtlabs.coreplatform.spiceservice.screeninglog.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mdtlabs.coreplatform.common.model.entity.SMSTemplate;
import org.json.simple.JSONObject;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.internal.InheritingConfiguration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.UnitConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.DiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.GlucoseLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.OldScreeningLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PregnancyAncDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ScreeningLogDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ScreeningResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.UserResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.DeviceDetails;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.spice.AccountWorkflow;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLogDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealth;
import com.mdtlabs.coreplatform.common.model.entity.spice.MentalHealthDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientAssessment;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientDiagnosis;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientSymptom;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.RedRiskNotification;
import com.mdtlabs.coreplatform.common.model.entity.spice.ScreeningLog;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repository.PatientAssessmentRepository;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.ScreeningMapper;
import com.mdtlabs.coreplatform.spiceservice.common.repository.PatientDiagnosisRepository;
import com.mdtlabs.coreplatform.spiceservice.common.repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.service.DeviceDetailsService;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientPregnancyDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.patientsymptom.service.PatientSymptomService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.screeninglog.repository.ScreeningLogRepository;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 * ScreeningLogServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in
 * ScreeningLogServiceImpl class.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 10, 2023
 */

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningLogServiceImplTest {

    @InjectMocks
    ScreeningLogServiceImpl screeningLogServiceImpl;

    @Mock
    AdminApiInterface apiInterface;
    @Mock
    BpLogService bpLogService;
    @Mock
    CustomizedModulesService customizedModulesService;
    @Mock
    DeviceDetailsService deviceDetailsService;
    @Mock
    GlucoseLogService glucoseLogService;
    @Mock
    MentalHealthService mentalHealthService;
    @Mock
    PatientAssessmentRepository assessmentRepository;
    @Mock
    PatientTrackerService patientTrackerService;
    @Mock
    ScreeningLogRepository screeningLogRepository;
    @Mock
    ScreeningMapper screeningMapper;
    @Mock
    PatientDiagnosisRepository patientDiagnosisRepository;
    @Mock
    ModelMapper modelMapper;
    @Mock
    private PatientSymptomService patientSymptomService;
    @Mock
    private RedRiskNotificationRepository redRiskNotificationRepository;
    @Mock
    private UserApiInterface userApiInterface;
    @Mock
    private NotificationApiInterface notificationApiInterface;

    @Mock
    private PatientPregnancyDetailsRepository patientPregnancyDetailsRepository;

    @Test
    @DisplayName("addScreeningLog screeningLogDTO Data Null Test")
    void addScreeningLogNullTest() {
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        Assertions.assertThrows(BadRequestException.class, () -> {
            screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        });
    }

    @Test
    @DisplayName("addScreeningLog BpLogDetails Null Test")
    void addScreeningLogNullTestNull() {
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.getBpLog().setBpLogDetails(null);
        Assertions.assertThrows(BadRequestException.class, () -> {
            screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        });
    }

    @Test
    @DisplayName("addScreeningLog screeningLogDTO Null Test")
    void addScreeningLogEmpty() {
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.getBpLog().setBpLogDetails(null);
        Assertions.assertThrows(BadRequestException.class, () -> {
            screeningLogServiceImpl.addScreeningLog(null);
        });
    }

    @Test
    @DisplayName("addScreeningLog Test Positive Cases")
    void addScreeningLog() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setReferredReasons(List.of("BP", "BG"));
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        Site site = TestDataProvider.getSiteObject();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setLatest(Boolean.FALSE);
        mentalHealth.setAssessmentTenantId(null);
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userHolder = mockStatic(UserSelectedTenantContextHolder.class);
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Map<String, Object> customizationModule = new HashMap<>();
        PatientAssessment assessment = TestDataProvider.getPatientAssessment();
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        glucoseLog.setDiabetes(List.of(TestDataProvider.getPregnancySymptomsDTO()));

        // Test Cases Values
        screeningLogDTO.setCustomizedWorkflows(List.of(customizationModule));
        screeningLogDTO.setGlucoseLog(glucoseLog);
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);

        // when
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        commonUtil.when(() -> CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);
        userHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1l);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(apiInterface.getSiteById("BearerTest", 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(assessment);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        customizedModulesService.createCustomizedModules(screeningLogDTO.getCustomizedWorkflows(),
                Constants.WORKFLOW_SCREENING, 1l);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);

        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        commonUtil.close();
        userContextHolder.close();
        userHolder.close();
    }

    @Test
    @DisplayName("addScreeningLog site Null Test")
    void addScreeningLogSiteNullTest() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userHolder = mockStatic(UserSelectedTenantContextHolder.class);
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(null, HttpStatus.OK);

        // when
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        userHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1l);
        when(apiInterface.getSiteById("BearerTest", 1l, 1L)).thenReturn(siteDetails);

        // then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> {
            screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        });
        commonUtil.close();
        userHolder.close();
    }

    @Test
    @DisplayName("addScreeningLogWithNewPatientTracker Test")
    void addScreeningLogWithNewPatientTracker() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setUnitMeasurement(UnitConstants.IMPERIAL);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setLatest(Boolean.FALSE);
        mentalHealth.setAssessmentTenantId(null);
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userHolder = mockStatic(UserSelectedTenantContextHolder.class);
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setPatientStatus(Constants.ENROLLED);
        Site site = TestDataProvider.getSiteObject();

        // setTest Data
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);

        // when
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        userHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1l);
        when(apiInterface.getSiteById("BearerTest", 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        when(screeningMapper.mapPatientTracker(new PatientTracker(), screeningLogDTO, site)).thenReturn(patientTracker);
        commonUtil.when(() -> CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);
        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        commonUtil.close();
        userContextHolder.close();
        userHolder.close();
    }

    @Test
    @DisplayName("addScreeningLogWithNewPatientTracker Test")
    void addScreeningLogWithNewPatientTrackerNullMental() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setSubstanceAbuse(null);
        screeningLogDTO.setSuicideScreener(null);
        screeningLogDTO.setPhq4(null);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userHolder = mockStatic(UserSelectedTenantContextHolder.class);
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Site site = TestDataProvider.getSiteObject();

        // setTest Data
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);

        // when
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        userHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1l);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(apiInterface.getSiteById("BearerTest", 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any( PatientAssessment.class))).thenReturn(patientAssessment);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        screeningLogDTO.setPhq4(null);
        when(screeningMapper.mapPatientTracker(new PatientTracker(), screeningLogDTO, site)).thenReturn(patientTracker);
        commonUtil.when(() -> CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);

        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        commonUtil.close();
        userHolder.close();
        userContextHolder.close();
    }

    @Test
    @DisplayName("addScreeningLogWithNewPatientTracker Test")
    void addScreeningLogWithNewPatientTrackerStatusTest() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setSubstanceAbuse(null);
        screeningLogDTO.setPhq4(null);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userHolder = mockStatic(UserSelectedTenantContextHolder.class);
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Site site = TestDataProvider.getSiteObject();
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();

        // when
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        userHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1l);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(apiInterface.getSiteById("BearerTest", 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save( any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        commonUtil.when(() -> CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);

        // test data
        screeningLogDTO.setPhq4(null);
        patientTracker.setPatientStatus("Other");
        patientTracker.setId(null);
        when(screeningMapper.mapPatientTracker(new PatientTracker(), screeningLogDTO, site)).thenReturn(patientTracker);
        when(patientTrackerService.addOrUpdatePatientTracker(patientTracker)).thenReturn(patientTracker);

        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        commonUtil.close();
        userHolder.close();
        userContextHolder.close();
    }

    @Test
    @DisplayName("addScreeningLog Test Positive Cases")
    void addScreeningLogTest() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setSubstanceAbuse(null);
        screeningLogDTO.setSuicideScreener(null);
        screeningLogDTO.setPhq4(null);
        screeningLogDTO.setUnitMeasurement("imperial");
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        screeningLogDTO.setPregnancyAnc(TestDataProvider.getPregnancyAncDTO());
        Site site = TestDataProvider.getSiteObject();
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);
        PatientPregnancyDetails existingPregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        pregnancyDetails.setLastMenstrualPeriodDate(new Date());
        pregnancyDetails.setEstimatedDeliveryDate( DateUtil.addDate(pregnancyDetails.getLastMenstrualPeriodDate(), 280));
        pregnancyDetails.setIsLatest(Constants.BOOLEAN_TRUE);
        pregnancyDetails.setPatientTrackId(patientTracker.getId());
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setTenantId(TestConstants.ONE);
        ResponseEntity<List<UserResponseDTO>> users = new ResponseEntity<>(List.of(userResponseDTO), HttpStatus.OK);
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        ResponseEntity<SMSTemplate> smsTemplate = new ResponseEntity<>(TestDataProvider.getSmsTemplate(), HttpStatus.OK);

        // when
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        patientTracker.setPatientStatus("Other");
        patientTracker.setScreeningLogId(1l);
        when(apiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.findById(1l)).thenReturn(Optional.ofNullable(screeningLog));
        when(patientPregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(),
                Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(existingPregnancyDetails);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        when(modelMapper.map(screeningLogDTO.getPregnancyAnc(), PatientPregnancyDetails.class)).thenReturn(pregnancyDetails);
        when(patientPregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        screeningLogDTO.setCustomizedWorkflows(List.of());
        screeningLogDTO.setGlucoseLog(TestDataProvider.getGlucoseLog());
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT, 1L, Constants.ROLE_RED_RISK_USER)).thenReturn(users);
        when(notificationApiInterface.saveOutBoundSms(anyString(), anyLong(), anyList())).thenReturn(Constants.MAIL_SMTP_SSL_TRUST);
        when(redRiskNotificationRepository.save(any(RedRiskNotification.class))).thenReturn(redRiskNotification);
        when(CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        when(notificationApiInterface.getSmsTemplateValues(Constants.AUTH_TOKEN_SUBJECT, TestConstants.ONE,
                Constants.TEMPLATE_TYPE_RED_RISK)).thenReturn(smsTemplate);
        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        Assertions.assertEquals(TestConstants.ONE, response.getPatientTrackId());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("addScreeningLog Test negative Cases")
    void createOrUpdatePregnancyDetail() {
        // given
        PregnancyAncDTO pregnancyAncDTO = new PregnancyAncDTO();
        pregnancyAncDTO.setIsPregnant(false);
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setSubstanceAbuse(null);
        screeningLogDTO.setSuicideScreener(null);
        screeningLogDTO.setPhq4(null);
        screeningLogDTO.setUnitMeasurement("imperial");
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        screeningLogDTO.setPregnancyAnc(pregnancyAncDTO);
        Site site = TestDataProvider.getSiteObject();
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        pregnancyDetails.setLastMenstrualPeriodDate(new Date());
        pregnancyDetails.setEstimatedDeliveryDate( DateUtil.addDate(pregnancyDetails.getLastMenstrualPeriodDate(), 280));
        pregnancyDetails.setIsLatest(Constants.BOOLEAN_TRUE);
        pregnancyDetails.setPatientTrackId(patientTracker.getId());
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setTenantId(TestConstants.ONE);
        ResponseEntity<List<UserResponseDTO>> users = new ResponseEntity<>(List.of(userResponseDTO), HttpStatus.OK);
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();

        // when
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        patientTracker.setPatientStatus("Other");
        patientTracker.setScreeningLogId(1l);
        when(apiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.findById(1l)).thenReturn(Optional.ofNullable(screeningLog));
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        screeningLogDTO.setCustomizedWorkflows(List.of());
        screeningLogDTO.setGlucoseLog(TestDataProvider.getGlucoseLog());
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT, 1L, Constants.ROLE_RED_RISK_USER)).thenReturn(users);
        when(notificationApiInterface.saveOutBoundSms(anyString(), anyLong(), anyList())).thenReturn(Constants.MAIL_SMTP_SSL_TRUST);
        when(redRiskNotificationRepository.save(any(RedRiskNotification.class))).thenReturn(redRiskNotification);
        when(CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);
        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        Assertions.assertEquals(TestConstants.ONE, response.getPatientTrackId());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("addScreeningLog Test Positive Cases")
    void addScreeningLogNullBioData() {
        // given
        List<MentalHealthDetails> mentalHealthDetails = List.of(TestDataProvider.getMentalHealthDetails());
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.getPhq4().setPhq4Score(7);
        screeningLogDTO.getPhq4().setPhq4RiskLevel(Constants.RISK_LEVEL);
        screeningLogDTO.getPhq4().setPhq4MentalHealth(mentalHealthDetails);
        screeningLogDTO.setSubstanceAbuse(null);
        screeningLogDTO.setSuicideScreener(null);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        Site site = TestDataProvider.getSite();
        site.setTenantId(1L);
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserSelectedTenantContextHolder> userHolder = mockStatic(UserSelectedTenantContextHolder.class);
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        Map<String, Object> customizationModule = new HashMap<String, Object>();
        screeningLogDTO.setCustomizedWorkflows(List.of(customizationModule));
        screeningLogDTO.setGlucoseLog(TestDataProvider.getGlucoseLog());
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        mentalHealth.setLatest(Boolean.TRUE);
        mentalHealth.setTenantId(patientTracker.getTenantId());
        mentalHealth.setAssessmentTenantId(1L);
        mentalHealth.setPhq4Score(screeningLogDTO.getPhq4().getPhq4Score());
        mentalHealth.setPhq4RiskLevel(screeningLogDTO.getPhq4().getPhq4RiskLevel());
        mentalHealth.setPhq4MentalHealth(screeningLogDTO.getPhq4().getPhq4MentalHealth());
        MentalHealth newMentalHealth = mentalHealth;
        newMentalHealth.setId(1L);

        // when
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        userHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1l);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(apiInterface.getSiteById("BearerTest", 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        commonUtil.when(() -> CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(newMentalHealth);
        doNothing().when(patientTrackerService).resetMentalHealthDetails(patientTracker);
        doNothing().when(mentalHealthService).setPhq4Score(mentalHealth);

        //then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        commonUtil.close();
        userHolder.close();
        userContextHolder.close();
    }


    @Test
    @DisplayName("getByPatientTrackIdAndIsLatest  Test")
    void getByPatientTrackIdAndIsLatest() {
        // given
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLog.setIsLatest(true);

        // when
        when(screeningLogRepository.findByIdAndIsDeletedAndIsLatest(1l, false, true)).thenReturn(screeningLog);

        // then
        ScreeningLog response = screeningLogServiceImpl.getByPatientTrackIdAndIsLatest(1l, true);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(screeningLog.getId(), response.getId());
        Assertions.assertTrue(response.getIsLatest());
    }

    @Test
    @DisplayName("getByIdAndIsLatest Test")
    void getByIdAndIsLatest() {
        // given
        TestDataProvider.init();
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLog.setIsLatest(true);

        // when
        when(screeningLogRepository.findByIdAndIsDeletedFalseAndIsLatestTrue(1l)).thenReturn(screeningLog);

        // then
        ScreeningLog response = screeningLogServiceImpl.getByIdAndIsLatest(1l);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(screeningLog.getId(), response.getId());
        Assertions.assertTrue(response.getIsLatest());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("getByIdAndIsLatest Test PatientTrackId Null")
    void getScreeningDetailsPatientTrackIdNull() {
        // given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setPatientTrackId(null);

        // then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> {
            screeningLogServiceImpl.getScreeningDetails(requestDTO);
        });
    }

    @Test
    @DisplayName("getByIdAndIsLatest Test PatientTrackId Null")
    void getScreeningDetailsScreeningIdNull() {
        // given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setScreeningId(null);

        // then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> {
            screeningLogServiceImpl.getScreeningDetails(requestDTO);
        });
    }

    @Test
    @DisplayName("getByIdAndIsLatest Test")
    void getScreeningDetails() {
        // given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setScreeningId(1l);
        requestDTO.setPatientTrackId(1l);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLog.setCreatedAt(new Date());
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        GlucoseLogDTO glucoseLogDTO = TestDataProvider.getGlucoseLogDTO();
        BpLog bpLog = TestDataProvider.getBpLog(80, 70, null, 0);
        ScreeningResponseDTO screeningLogResponseDTO = TestDataProvider.getScreeningResponseDTO();
        screeningLogResponseDTO.setGlucoseLog(glucoseLogDTO);
        screeningLogResponseDTO.setVillage("village");
        screeningLogResponseDTO.setIsPregnant(true);
        bpLog.setHeight(65.41d);
        bpLog.setIsRegularSmoker(false);
        bpLog.setWeight(150.44d);
        PatientDiagnosis patientDiagnosis = TestDataProvider.getPatientDiagnosis();
        DiagnosisDTO diagnosisDTO = TestDataProvider.getDiagnosisDTO();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setConfirmDiagnosis(List.of(Constants.PRE_DIABETES, Constants.LIQUOR, Constants.DEPRESSION,
                Constants.HYPERTENSION, Constants.SUBSTANCE_DISORDER_ALCOHOL));
        patientTracker.setIsPregnant(true);
        patientTracker.setVillage("village");

        // Test Data
        List<BpLogDetails> bpLogDetails = new ArrayList<BpLogDetails>();
        BpLogDetails bpLogDetailsFirst = new BpLogDetails();
        bpLogDetailsFirst.setSystolic(80);
        bpLogDetailsFirst.setDiastolic(90);
        BpLogDetails bpLogDetailsSecond = new BpLogDetails();
        bpLogDetailsSecond.setSystolic(80);
        bpLogDetailsSecond.setDiastolic(90);
        bpLogDetails.add(bpLogDetailsSecond);
        bpLogDetails.add(bpLogDetailsFirst);
        bpLog.setBpLogDetails(bpLogDetails);
        bpLog.setId(1l);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        UserDTO userDTO = TestDataProvider.getUserDTO();
        Country country = TestDataProvider.getCountry();
        country.setUnitMeasurement(UnitConstants.IMPERIAL);
        userDTO.setCountry(country);
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);

        //when
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(screeningLogRepository.findByIdAndIsDeletedAndIsLatest(1l, false, true)).thenReturn(screeningLog);
        when(patientTrackerService.getPatientTrackerById(1L)).thenReturn(patientTracker);
        when(modelMapper.map(screeningLog, new TypeToken<ScreeningResponseDTO>() {
        }.getType())).thenReturn(screeningLogResponseDTO);
        when(modelMapper.map(glucoseLog, new TypeToken<GlucoseLogDTO>() {
        }.getType())).thenReturn(glucoseLogDTO);

        when(modelMapper.map(screeningLog, new TypeToken<ScreeningResponseDTO>() {
        }.getType())).thenReturn(screeningLogResponseDTO);
        when(modelMapper.map(screeningLog, ScreeningResponseDTO.class)).thenReturn(screeningLogResponseDTO);
        when(modelMapper.map(patientDiagnosis, DiagnosisDTO.class)).thenReturn(diagnosisDTO);

        when(patientDiagnosisRepository.findByPatientTrackIdAndIsActiveAndIsDeleted(
                1l, Boolean.TRUE, Boolean.FALSE)).thenReturn(patientDiagnosis);
        when(patientTrackerService.getPatientTrackerById(1l)).thenReturn(patientTracker);
        when(glucoseLogService.getGlucoseLogByPatientTrackId(1l)).thenReturn(glucoseLog);
        when(bpLogService.getPatientTodayBpLog(1l)).thenReturn(bpLog);
        when(mentalHealthService.getMentalHealthByPatientTrackerId(1l)).thenReturn(mentalHealth);

        // then
        ScreeningResponseDTO response = screeningLogServiceImpl.getScreeningDetails(requestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(bpLog.getBpLogDetails().size(), response.getBpLogDetails().size());
        Assertions.assertEquals(Constants.HYPERTENSION, response.getDiagnosis().getDiagnosisHypertension());
        Assertions.assertEquals(Constants.PRE_DIABETES, response.getDiagnosis().getDiagnosisDiabetes());
        Assertions.assertEquals(List.of(Constants.SUBSTANCE_DISORDER_ALCOHOL),
                response.getDiagnosis().getSubstanceDisorderDiagnosis());
        Assertions.assertEquals(List.of(Constants.DEPRESSION), response.getDiagnosis().getMentalHealthDiagnosis());
        userContextHolder.close();
        commonUtil.close();
    }

    @Test
    @DisplayName("getScreeningDetailsNullGlucose Test")
    void getScreeningDetailsNullGlucose() {
        // given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setScreeningId(1l);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLog.setCreatedAt(new Date());
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        GlucoseLogDTO glucoseLogDTO = TestDataProvider.getGlucoseLogDTO();
        ScreeningResponseDTO screeningLogResponseDTO = TestDataProvider.getScreeningResponseDTO();
        PatientDiagnosis patientDiagnosis = TestDataProvider.getPatientDiagnosis();
        DiagnosisDTO diagnosisDTO = TestDataProvider.getDiagnosisDTO();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        // when
        when(screeningLogRepository.findByIdAndIsDeletedAndIsLatest(1l, false, true)).thenReturn(screeningLog);
        when(modelMapper.map(screeningLog, ScreeningResponseDTO.class)).thenReturn(screeningLogResponseDTO);
        when(modelMapper.map(patientDiagnosis, DiagnosisDTO.class)).thenReturn(diagnosisDTO);
        when(modelMapper.map(screeningLog, new TypeToken<ScreeningResponseDTO>() {
        }.getType())).thenReturn(screeningLogResponseDTO);
        when(patientDiagnosisRepository.findByPatientTrackIdAndIsActiveAndIsDeleted(
                1l, Boolean.TRUE, Boolean.FALSE)).thenReturn(patientDiagnosis);
        when(modelMapper.map(glucoseLog, new TypeToken<GlucoseLogDTO>() {
        }.getType())).thenReturn(glucoseLogDTO);
        when(glucoseLogService.getGlucoseLogByPatientTrackId(1l)).thenReturn(null);
        when(bpLogService.getPatientTodayBpLog(1l)).thenReturn(null);
        when(mentalHealthService.getMentalHealthByPatientTrackerId(1l)).thenReturn(mentalHealth);
        // then
        ScreeningResponseDTO response = screeningLogServiceImpl.getScreeningDetails(requestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("getScreeningDetailsNullGlucose Test")
    void getScreeningDetailsTest() {
        // given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setScreeningId(1l);
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        screeningLog.setCreatedAt(new Date());
        GlucoseLog glucoseLog = TestDataProvider.getGlucoseLog();
        GlucoseLogDTO glucoseLogDTO = TestDataProvider.getGlucoseLogDTO();
        ScreeningResponseDTO screeningLogResponseDTO = TestDataProvider.getScreeningResponseDTO();
        DiagnosisDTO diagnosticDTO = TestDataProvider.getDiagnosisDTO();
        diagnosticDTO.setConfirmDiagnosis(List.of(Constants.ANXIETY, Constants.DEPRESSION));
        screeningLogResponseDTO.setDiagnosis(diagnosticDTO);
        PatientDiagnosis patientDiagnosis = TestDataProvider.getPatientDiagnosis();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();
        MockedStatic<UserContextHolder> userContextHolder = mockStatic(UserContextHolder.class);
        MockedStatic<UserSelectedTenantContextHolder> userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);
        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        MockedStatic<UserTenantsContextHolder> userTenantsContext = mockStatic(UserTenantsContextHolder.class);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.getCountry().setUnitMeasurement("imperial");
        // when
        when(screeningLogRepository.findByIdAndIsDeletedAndIsLatest(1l, false, true))
                .thenReturn(screeningLog);
        when(modelMapper.map(screeningLog, ScreeningResponseDTO.class)).thenReturn(screeningLogResponseDTO);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
        when(modelMapper.map(screeningLog, new TypeToken<ScreeningResponseDTO>() {
        }.getType())).thenReturn(screeningLogResponseDTO);
        when(patientDiagnosisRepository.findByPatientTrackIdAndIsActiveAndIsDeleted(
                1l, Boolean.TRUE, Boolean.FALSE)).thenReturn(patientDiagnosis);
        when(modelMapper.map(glucoseLog, new TypeToken<GlucoseLogDTO>() {
        }.getType())).thenReturn(glucoseLogDTO);
        when(modelMapper.map(patientDiagnosis, DiagnosisDTO.class)).thenReturn(diagnosticDTO);
        when(glucoseLogService.getGlucoseLogByPatientTrackId(1l)).thenReturn(null);
        when(bpLogService.getPatientTodayBpLog(1l)).thenReturn(null);
        when(mentalHealthService.getMentalHealthByPatientTrackerId(1l)).thenReturn(mentalHealth);
        // then
        ScreeningResponseDTO response = screeningLogServiceImpl.getScreeningDetails(requestDTO);
        Assertions.assertNotNull(response);
        userSelectedTenantContextHolder.close();
        commonUtil.close();
        userContextHolder.close();
        userTenantsContext.close();
    }

    @Test
    void addOldScreeningLogWithNull() {
        //then
        Assertions.assertThrows(BadRequestException.class, () -> screeningLogServiceImpl
                .addOldScreeningLog(null));
    }

    @Test
    @DisplayName("addOldScreeningLog Test positive cases")
    void addOldScreeningLog() {
        // given
        TestDataProvider.init();
        OldScreeningLogDTO oldScreeningLogDTO = TestDataProvider.constructOldScreeningLogDto();
        AccountWorkflow accountWorkflow = TestDataProvider.getAccountWorkflow();
        accountWorkflow.setId(1L);
        DeviceDetails deviceDetails = TestDataProvider.getDeviceDetails();
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setUnitMeasurement("imperial");
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        screeningLogDTO.setPregnancyAnc(TestDataProvider.getPregnancyAncDTO());
        Site site = TestDataProvider.getSiteObject();
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);
        PatientPregnancyDetails existingPregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        pregnancyDetails.setLastMenstrualPeriodDate(new Date());
        pregnancyDetails.setEstimatedDeliveryDate( DateUtil.addDate(pregnancyDetails.getLastMenstrualPeriodDate(),
                280));
        pregnancyDetails.setIsLatest(Constants.BOOLEAN_TRUE);
        pregnancyDetails.setPatientTrackId(patientTracker.getId());
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setTenantId(TestConstants.ONE);
        ResponseEntity<List<UserResponseDTO>> users = new ResponseEntity<>(List.of(userResponseDTO), HttpStatus.OK);
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();

        // when
        TestDataProvider.getStaticMock();
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(apiInterface.getWorkflowByRefId(Constants.AUTH_TOKEN_SUBJECT, 1L,
                oldScreeningLogDTO.getCustomized_workflows().get(0).get("_id").toString())).thenReturn(accountWorkflow);
        doNothing().when(screeningMapper).constructScreeningLogDto(oldScreeningLogDTO, screeningLogDTO);
        when(apiInterface.getSiteByRefId(Constants.AUTH_TOKEN_SUBJECT, 1L, oldScreeningLogDTO.getSiteId()))
                .thenReturn(site);
        when(deviceDetailsService.findByRefId(oldScreeningLogDTO.getDevice_info_id())).thenReturn(deviceDetails);
        patientTracker.setPatientStatus("Other");
        patientTracker.setScreeningLogId(1l);
        when(apiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.findById(1l)).thenReturn(Optional.ofNullable(screeningLog));
        when(patientPregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(),
                Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(existingPregnancyDetails);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        when(modelMapper.map(screeningLogDTO.getPregnancyAnc(), PatientPregnancyDetails.class))
                .thenReturn(pregnancyDetails);
        when(patientPregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT, 1L,
                Constants.ROLE_RED_RISK_USER)).thenReturn(users);
        when(notificationApiInterface.saveOutBoundSms(anyString(), anyLong(), anyList()))
                .thenReturn(Constants.MAIL_SMTP_SSL_TRUST);
        when(redRiskNotificationRepository.save(any(RedRiskNotification.class))).thenReturn(redRiskNotification);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);

        // then
        ScreeningLog screeningLogResponse = screeningLogServiceImpl.addOldScreeningLog(oldScreeningLogDTO);
        Assertions.assertNotNull(screeningLogResponse);
        Assertions.assertNotNull(screeningLogResponse.getId());
        Assertions.assertEquals(site.getId(), screeningLogResponse.getSiteId());
        Assertions.assertEquals(site.getCountryId(), screeningLogResponse.getCountryId());
        Assertions.assertEquals(deviceDetails.getId(), screeningLogResponse.getDeviceInfoId());
        TestDataProvider.cleanUp();
    }

    @Test
    void setPregnancySymptoms() {
        //given
        TestDataProvider.init();
        PregnancyAncDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncDTO();
        PatientSymptom patientSymptom = TestDataProvider.getPatientSymptom();
        patientSymptom.setType(Constants.PREGNANCY_SYMPTOMS);
        patientSymptom.setBpLogId(1L);
        patientSymptom.setPatientPregnancyId(TestConstants.ONE);
        patientSymptom.setGlucoseLogId(TestConstants.ONE);
        List<PatientSymptom> patientSymptoms = List.of(patientSymptom);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        ResponseEntity<List<UserResponseDTO>> userResponseList = new ResponseEntity<>(List.of(userResponseDTO),
                HttpStatus.OK);
        List<SmsDTO> smsDTOList = List.of(TestDataProvider.getSmsDTO());
        ResponseEntity<SMSTemplate> smsTemplate = new ResponseEntity<>(TestDataProvider.getSmsTemplate(), HttpStatus.OK);

        //when
        TestDataProvider.getStaticMock();
        when(patientSymptomService.addPatientSymptoms(patientSymptoms)).thenReturn(patientSymptoms);
        when(redRiskNotificationRepository.save(redRiskNotification)).thenReturn(redRiskNotification);
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT,
                1L, Constants.ROLE_RED_RISK_USER)).thenReturn(userResponseList);
        when(notificationApiInterface.saveOutBoundSms(Constants.AUTH_TOKEN_SUBJECT, 1L, smsDTOList))
                .thenReturn("success");
        when(notificationApiInterface.getSmsTemplateValues(Constants.AUTH_TOKEN_SUBJECT, TestConstants.ONE,
                Constants.TEMPLATE_TYPE_RED_RISK)).thenReturn(smsTemplate);

        //then
        screeningLogServiceImpl.setPregnancySymptoms(pregnancyAncDTO, TestConstants.ONE, TestConstants.ONE,
                patientTracker, TestConstants.ONE, TestConstants.ONE, TestConstants.ONE);
        verify(patientSymptomService).addPatientSymptoms(patientSymptoms);
        TestDataProvider.cleanUp();
    }

    @Test
    void setPregnancySymptomsNullTest() {
        //given
        TestDataProvider.init();
        PregnancyAncDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncDTO();
        PatientSymptom patientSymptom = TestDataProvider.getPatientSymptom();
        patientSymptom.setType(Constants.PREGNANCY_SYMPTOMS);
        patientSymptom.setBpLogId(1L);
        patientSymptom.setPatientPregnancyId(TestConstants.ONE);
        patientSymptom.setGlucoseLogId(null);
        List<PatientSymptom> patientSymptoms = List.of(patientSymptom);
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        ResponseEntity<List<UserResponseDTO>> userResponseList = new ResponseEntity<>(List.of(userResponseDTO),
                HttpStatus.OK);
        List<SmsDTO> smsDTOList = List.of(TestDataProvider.getSmsDTO());
        ResponseEntity<SMSTemplate> smsTemplate = new ResponseEntity<>(TestDataProvider.getSmsTemplate(), HttpStatus.OK);

        //when
        TestDataProvider.getStaticMock();
        when(patientSymptomService.addPatientSymptoms(patientSymptoms)).thenReturn(patientSymptoms);
        when(redRiskNotificationRepository.save(redRiskNotification)).thenReturn(redRiskNotification);
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT,
                1L, Constants.ROLE_RED_RISK_USER)).thenReturn(userResponseList);
        when(notificationApiInterface.saveOutBoundSms(Constants.AUTH_TOKEN_SUBJECT, 1L, smsDTOList))
                .thenReturn("success");
        when(notificationApiInterface.getSmsTemplateValues(Constants.AUTH_TOKEN_SUBJECT, TestConstants.ONE,
                Constants.TEMPLATE_TYPE_RED_RISK)).thenReturn(smsTemplate);

        //then
        screeningLogServiceImpl.setPregnancySymptoms(pregnancyAncDTO, TestConstants.ONE, null,
                patientTracker, TestConstants.ONE, TestConstants.ONE, TestConstants.ONE);
        verify(patientSymptomService).addPatientSymptoms(patientSymptoms);
        TestDataProvider.cleanUp();
    }

    @Test
    void addScreeningLogPregnancyFalse() {
        // given
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setUnitMeasurement("imperial");
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        Site site = TestDataProvider.getSiteObject();
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        MentalHealth mentalHealth = TestDataProvider.getMentalHealth();

        // when
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        patientTracker.setPatientStatus("Other");
        patientTracker.setScreeningLogId(1l);
        patientTracker.setCageAid(1);
        when(apiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);
        when(assessmentRepository.save(any(PatientAssessment.class))).thenReturn(patientAssessment);
        when(mentalHealthService.createMentalHealth(any(MentalHealth.class), any(PatientTracker.class), eq(Boolean.TRUE))).thenReturn(mentalHealth);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.findById(1l)).thenReturn(Optional.ofNullable(screeningLog));
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        screeningLogDTO.setCustomizedWorkflows(List.of());
        screeningLogDTO.setGlucoseLog(TestDataProvider.getGlucoseLog());
        when(CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);

        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        Assertions.assertEquals(TestConstants.ONE, response.getPatientTrackId());
        TestDataProvider.cleanUp();
    }

    @Test
    @DisplayName("addScreeningLog Test Positive Cases")
    void addScreeningLogPregnancyTest() {
        // given
        PregnancyAncDTO pregnancyAncDTO = new PregnancyAncDTO();
        pregnancyAncDTO.setIsPregnant(true);
        ScreeningLogDTO screeningLogDTO = TestDataProvider.getScreeningLogDTO();
        screeningLogDTO.setSubstanceAbuse(null);
        screeningLogDTO.setSuicideScreener(null);
        screeningLogDTO.setPhq4(null);
        screeningLogDTO.setUnitMeasurement("imperial");
        ScreeningLog screeningLog = TestDataProvider.getScreeningLog();
        PatientAssessment patientAssessment = TestDataProvider.getPatientAssessment();
        screeningLogDTO.getBpLog().setBpLogDetails(TestDataProvider.getBpLogDetails());
        screeningLogDTO.setPregnancyAnc(pregnancyAncDTO);
        Site site = TestDataProvider.getSiteObject();
        ScreeningLog screeningLogWithId = TestDataProvider.getScreeningLog();
        ScreeningLog screeningLogWithOutId = new ScreeningLog();
        ScreeningLog newScreeningLog = new ScreeningLog();
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setAge(36);
        screeningLogWithId.setId(1l);
        screeningLogWithOutId.setIsLatest(true);
        ResponseEntity<Site> siteDetails = new ResponseEntity<>(site, HttpStatus.OK);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(1L);
        PatientPregnancyDetails existingPregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        PatientPregnancyDetails pregnancyDetails = TestDataProvider.getPatientPregnancyDetails();
        pregnancyDetails.setLastMenstrualPeriodDate(new Date());
        pregnancyDetails.setEstimatedDeliveryDate( DateUtil.addDate(pregnancyDetails.getLastMenstrualPeriodDate(), 280));
        pregnancyDetails.setIsLatest(Constants.BOOLEAN_TRUE);
        pregnancyDetails.setPatientTrackId(patientTracker.getId());
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setTenantId(TestConstants.ONE);
        ResponseEntity<List<UserResponseDTO>> users = new ResponseEntity<>(List.of(userResponseDTO), HttpStatus.OK);
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
//        MockedStatic<CommonUtil> commonUtil = mockStatic(CommonUtil.class);
        // when
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        patientTracker.setPatientStatus("Other");
        patientTracker.setScreeningLogId(1l);
        when(apiInterface.getSiteById(Constants.AUTH_TOKEN_SUBJECT, 1l, 1L)).thenReturn(siteDetails);
        when(patientTrackerService.findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted("123qwe456",
                1l, Constants.BOOLEAN_FALSE)).thenReturn(patientTracker);

        when(assessmentRepository.save(new PatientAssessment(1l,
                1l, Constants.SCREENING, null, 1l, null, null))).thenReturn(patientAssessment);
        when(screeningMapper.mapScreeningLog(screeningLogDTO, newScreeningLog, site)).thenReturn(screeningLog);
        when(screeningMapper.mapPatientTracker(patientTracker, screeningLogDTO, site)).thenReturn(patientTracker);
        when(screeningLogRepository.findById(1l)).thenReturn(Optional.ofNullable(screeningLog));
        when(patientPregnancyDetailsRepository.findByPatientTrackIdAndIsLatestAndIsDeleted(patientTracker.getId(),
                Constants.BOOLEAN_TRUE, Constants.BOOLEAN_FALSE)).thenReturn(existingPregnancyDetails);
        when(screeningLogRepository.save(screeningLogWithOutId)).thenReturn(screeningLogWithId);
        when(modelMapper.map(screeningLogDTO.getPregnancyAnc(), PatientPregnancyDetails.class)).thenReturn(pregnancyDetails);
        when(patientPregnancyDetailsRepository.save(pregnancyDetails)).thenReturn(pregnancyDetails);
        screeningLogDTO.setCustomizedWorkflows(List.of());
        screeningLogDTO.setGlucoseLog(TestDataProvider.getGlucoseLog());
        when(userApiInterface.getUsersByRoleName(Constants.AUTH_TOKEN_SUBJECT, 1L, Constants.ROLE_RED_RISK_USER)).thenReturn(users);
        when(notificationApiInterface.saveOutBoundSms(anyString(), anyLong(), anyList())).thenReturn(Constants.MAIL_SMTP_SSL_TRUST);
        when(redRiskNotificationRepository.save(any(RedRiskNotification.class))).thenReturn(redRiskNotification);
        when(CommonUtil.isGlucoseLogGiven(screeningLogDTO.getGlucoseLog())).thenReturn(true);

        // then
        ScreeningLog response = screeningLogServiceImpl.addScreeningLog(screeningLogDTO);
        Assertions.assertNotNull(siteDetails.getBody());
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getId());
        Assertions.assertEquals(site.getId(), response.getSiteId());
        Assertions.assertEquals(site.getCountryId(), response.getCountryId());
        Assertions.assertEquals(TestConstants.ONE, response.getPatientTrackId());
        TestDataProvider.cleanUp();
    }
}

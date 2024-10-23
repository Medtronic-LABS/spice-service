package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.CultureDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.CommonLists;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.RedRiskNotification;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SMSTemplate;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.impl.AssessmentServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.common.Repository.RedRiskNotificationRepository;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;


/**
 * <p>
 * AssessmentControllerTest class is used to test each and every method
 * for both positive and negative with respective scenarios.
 * <p/>
 *
 *
 *
 * @author Jaganathan.R created on Jan 30 2023.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssessmentServiceImplTest {

    @InjectMocks
    private AssessmentServiceImpl assessmentService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private StaticDataService staticDataService;

    @Mock
    private RiskAlgorithm riskAlgorithm;
    @Mock
    private RedRiskNotificationRepository notificationRepository;

    @Mock
    private NotificationApiInterface notificationApiInterface;

    @Mock
    private UserServiceApiInterface userApiInterface;

    @Mock
    private CustomizedModulesService customizedModulesService;

    @Test
    @DisplayName("AddRedRiskNotification Test")
    void addRedRiskNotification() {
        //given
        ReflectionTestUtils.setField(assessmentService, TestConstants.ENABLE_NOTIFICATION, Boolean.TRUE);
        List<SmsDTO> smsDTOS = List.of(TestDataProvider.getSmsDTO());
        List<UserResponseDTO> users = List.of(TestDataProvider.getUserResponseDTO());
        SMSTemplate smsTemplate = TestDataProvider.getSmsTemplate();
        ResponseEntity<SMSTemplate> smsResponseEntity = new ResponseEntity<>(smsTemplate, HttpStatus.OK);
        ResponseEntity<List<UserResponseDTO>> responseEntity = new ResponseEntity<>(users, HttpStatus.OK);
        TestDataProvider.init();
        RedRiskNotification redRiskNotification = TestDataProvider.getRedRiskNotification();
        //when
        when(notificationRepository.save(redRiskNotification)).thenReturn(redRiskNotification);
        TestDataProvider.getStaticMock();
        when(userApiInterface.getUsersByRoleName(TestConstants.BEARER_TEST,
                UserSelectedTenantContextHolder.get(), Constants.ROLE_RED_RISK_USER)).thenReturn(responseEntity);
        when(notificationApiInterface.getSmsTemplateValues(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), Constants.TEMPLATE_TYPE_RED_RISK)).thenReturn(smsResponseEntity);
        when(notificationApiInterface.saveOutBoundSms(TestConstants.BEARER_TEST,
                UserSelectedTenantContextHolder.get(), smsDTOS)).thenReturn("");
        //then
        assessmentService.addRedRiskNotification(Constants.STRING_ONE, Constants.STRING_ONE, Constants.STRING_ONE);
        Assertions.assertNotNull(redRiskNotification);
        TestDataProvider.cleanUp();
    }

    @Test
    public void testCreateAssessmentWithAfrica() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        MockedStatic<com.mdtlabs.coreplatform.spiceservice.common.CommonUtil> commonUtilMockedStatic = mockStatic(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil.class);
        CommonLists commonListInstance = mock(CommonLists.class);
        commonUtilMockedStatic.when(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil::getCommonListsInstance).thenReturn(commonListInstance);

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
//        assessmentDTO.setRelatedPersonFhirId("123");
        assessmentDTO.setRequestFrom(com.mdtlabs.coreplatform.spiceservice.common.Constants.AFRICA);
        assessmentDTO.setReferralTicketType("Referred");
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        glucoseLogDTO.setGlucoseType("");
        glucoseLogDTO.setGlucoseValue(1D);
        assessmentDTO.setGlucoseLog(glucoseLogDTO);
        assessmentDTO.setNcdSymptoms(List.of(TestDataProvider.getSymptomDTO()));
        BpLogDTO bpLogDTO = new BpLogDTO();
        bpLogDTO.setAvgDiastolic(32D);
        bpLogDTO.setAvgDiastolic(77D);
        assessmentDTO.setBpLog(bpLogDTO);
        Symptom symptom = new Symptom();
        symptom.setId(1L);
        assessmentDTO.setSymptoms(List.of(symptom));
        Culture culture = new Culture();
        culture.setId(1L);
        assessmentDTO.setCustomizedWorkflows(List.of(Map.of(com.mdtlabs.coreplatform.spiceservice.common.Constants.ID, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_FIVE)));
        PregnancyDetailsDTO pregnancyAncDTO = new PregnancyDetailsDTO();

        PregnancySymptomDTO pregnancySymptomDTO = new PregnancySymptomDTO();
        pregnancySymptomDTO.setName("");
        pregnancyAncDTO.setPregnancySymptoms(List.of(pregnancySymptomDTO));
        assessmentDTO.setPregnancyAnc(pregnancyAncDTO);

        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType = List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType = List.of(AppointmentType.HH_VISIT);
        ScreeningLog screeningLog = new ScreeningLog();
        screeningLog.setPatientStatus(com.mdtlabs.coreplatform.spiceservice.common.Constants.ENROLLED);
        screeningLog.setRiskLevel(com.mdtlabs.coreplatform.spiceservice.common.Constants.HIGH);
        screeningLog.setInitialReview(Boolean.TRUE);
        screeningLog.setRedRisk(Boolean.FALSE);
        Message message = new Message();
        message.setCategory("Moderate");
        message.setId(1L);


        //when
        when(fhirServiceApiInterface.getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class))).thenReturn(screeningLog);
        when(staticDataService.findCulture(com.mdtlabs.coreplatform.spiceservice.common.Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class))).thenReturn("");
        when(commonListInstance.getCultureValuesMap()).thenReturn(new HashMap<>());
        when(commonListInstance.getMessages()).thenReturn(List.of(message));
        when(commonListInstance.getCultureValuesMap()).thenReturn(Map.of(1L, Map.of(com.mdtlabs.coreplatform
                .spiceservice.common.Constants.CULTURE_VALUE_MESSAGE, Map.of(1L, ""))));
        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), assessmentDTO)).thenReturn(assessmentDTO);
        doNothing().when(customizedModulesService).createCustomizedModules(assessmentDTO.getCustomizedWorkflows(),
                com.mdtlabs.coreplatform.spiceservice.common.Constants.WORKFLOW_ENROLLMENT, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE);
//        when(notificationRepository.save(any(RedRiskNotification.class))).thenReturn(new RedRiskNotification());

        AssessmentDTO ncdAssessment = assessmentService.createNcdAssessment(assessmentDTO);
        Assertions.assertNotNull(ncdAssessment);

        TestDataProvider.cleanUp();
        commonUtilMockedStatic.close();
    }
}

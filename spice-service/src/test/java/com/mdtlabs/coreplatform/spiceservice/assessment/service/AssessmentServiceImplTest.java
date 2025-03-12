package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RiskAlgorithmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.OtherSymptomsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncChildDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiarrhoeaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FeverDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AncDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CBSDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CBSNotificationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.repo.CBSurveillanceRepository;
import com.mdtlabs.coreplatform.spiceservice.common.CommonLists;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.RiskLevelAlgorithm;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CBSurveillance;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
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

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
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

    @Mock
    private RiskLevelAlgorithm riskLevelAlgorithm;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CBSurveillanceRepository cbSurveillanceRepository;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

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
        MockedStatic<com.mdtlabs.coreplatform.spiceservice.common.CommonUtil> commonUtilMockedStatic = mockStatic(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil.class);
        CommonLists commonListInstance = mock(CommonLists.class);
        commonUtilMockedStatic.when(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil::getCommonListsInstance).thenReturn(commonListInstance);


        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setId(String.valueOf(1L));

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setEncounter(encounter);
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

        List<MetaDataDTO> messageMetaData = new ArrayList<>();
        MetaDataDTO metaData = new MetaDataDTO();
        metaData.setId(1l);
        metaData.setCategory("Moderate");

        MetaDataDTO metaData2 = new MetaDataDTO();
        metaData2.setId(2l);
        metaData2.setCategory("Red");

        messageMetaData.add(metaData);
        messageMetaData.add(metaData2);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class))).thenReturn(screeningLog);
        when(staticDataService.findCulture(com.mdtlabs.coreplatform.spiceservice.common.Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class))).thenReturn("Moderate");

        when(staticDataService.getMessageMetaData()).thenReturn(messageMetaData);
//        when(commonListInstance.getMessages()).thenReturn(List.of(message));
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);
        doNothing().when(customizedModulesService).createCustomizedModules(assessmentDTO.getCustomizedWorkflows(),
                com.mdtlabs.coreplatform.spiceservice.common.Constants.WORKFLOW_ENROLLMENT, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE);
//        when(notificationRepository.save(any(RedRiskNotification.class))).thenReturn(new RedRiskNotification());

        AssessmentDTO ncdAssessment = assessmentService.createNcdAssessment(assessmentDTO);
        Assertions.assertNotNull(ncdAssessment);
        assertEquals(ncdAssessment, assessmentDTO);
        verify(fhirServiceApiInterface).getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class));
        verify(fhirServiceApiInterface).assessmentCreate(any(), any(), any());

        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class))).thenReturn("High");
        when(staticDataService.getMessageMetaData()).thenReturn(messageMetaData);
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);
        doNothing().when(customizedModulesService).createCustomizedModules(assessmentDTO.getCustomizedWorkflows(),
                com.mdtlabs.coreplatform.spiceservice.common.Constants.WORKFLOW_ENROLLMENT, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE);
        AssessmentDTO ncdAssessment2 = assessmentService.createNcdAssessment(assessmentDTO);

        assertNotNull(ncdAssessment2);
        assertEquals(ncdAssessment2, assessmentDTO);
        verify(fhirServiceApiInterface, times(2)).getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class));
        verify(fhirServiceApiInterface, times(2)).assessmentCreate(any(), any(), any());
        verify(riskAlgorithm, times(2)).getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class));

        commonUtilMockedStatic.close();
        TestDataProvider.cleanUp();
    }


    @Test
    public void testCreateBpAssessment() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        MockedStatic<com.mdtlabs.coreplatform.spiceservice.common.CommonUtil> commonUtilMockedStatic = mockStatic(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil.class);
        CommonLists commonListInstance = mock(CommonLists.class);
        commonUtilMockedStatic.when(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil::getCommonListsInstance).thenReturn(commonListInstance);

        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setId(String.valueOf(1L));

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();

        assessmentDTO.setEncounter(encounter);
        assessmentDTO.setAssessmentTakenOn(new Date());

        ScreeningLog screeningLog = new ScreeningLog();
        screeningLog.setPatientStatus(com.mdtlabs.coreplatform.spiceservice.common.Constants.ENROLLED);
        screeningLog.setRiskLevel(com.mdtlabs.coreplatform.spiceservice.common.Constants.HIGH);
        screeningLog.setInitialReview(Boolean.TRUE);
        screeningLog.setRedRisk(Boolean.TRUE);
        screeningLog.setIsPregnant(Boolean.TRUE);

        Culture culture = new Culture();
        culture.setId(1L);

        List<MetaDataDTO> messageMetaData = new ArrayList<>();
        MetaDataDTO metaData = new MetaDataDTO();
        metaData.setId(1l);
        metaData.setCategory("Moderate");

        MetaDataDTO metaData2 = new MetaDataDTO();
        metaData2.setId(2l);
        metaData2.setCategory("Red");

        messageMetaData.add(metaData);
        messageMetaData.add(metaData2);

        BpLogDTO existingBpLog = new BpLogDTO();
        existingBpLog.setBpTakenOn(new Date());

        //when
        when(fhirServiceApiInterface.getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class))).thenReturn(screeningLog);
        when(fhirServiceApiInterface.getExistingBpLog(any(), any(), any())).thenReturn(existingBpLog);
        when(staticDataService.findCulture(com.mdtlabs.coreplatform.spiceservice.common.Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(staticDataService.getMessageMetaData()).thenReturn(messageMetaData);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class))).thenReturn("Moderate");
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);

        assessmentService.createBpAssessment(assessmentDTO);
        verify(fhirServiceApiInterface).getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class));
        verify(fhirServiceApiInterface).getExistingBpLog(any(), any(), any());
        verify(fhirServiceApiInterface).assessmentCreate(any(), any(), any());

        when(fhirServiceApiInterface.getExistingBpLog(any(), any(), any())).thenReturn(null);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class))).thenReturn("High");
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);
        assessmentService.createBpAssessment(assessmentDTO);
//        verify(staticDataService, times(2)).getMessageMetaData();
        verify(fhirServiceApiInterface, times(2)).assessmentCreate(any(), any(), any());

        TestDataProvider.cleanUp();
        commonUtilMockedStatic.close();
    }

    @Test
    public void testCreateGlucoseLog() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        MockedStatic<com.mdtlabs.coreplatform.spiceservice.common.CommonUtil> commonUtilMockedStatic = mockStatic(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil.class);
        CommonLists commonListInstance = mock(CommonLists.class);
        commonUtilMockedStatic.when(com.mdtlabs.coreplatform.spiceservice.common.CommonUtil::getCommonListsInstance).thenReturn(commonListInstance);

        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setId(String.valueOf(1L));

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setEncounter(encounter);
        assessmentDTO.setAssessmentTakenOn(new Date());

        ScreeningLog screeningLog = new ScreeningLog();
        screeningLog.setPatientStatus(com.mdtlabs.coreplatform.spiceservice.common.Constants.ENROLLED);
        screeningLog.setRiskLevel(com.mdtlabs.coreplatform.spiceservice.common.Constants.HIGH);
        screeningLog.setInitialReview(Boolean.TRUE);
        screeningLog.setRedRisk(Boolean.FALSE);
        screeningLog.setIsPregnant(Boolean.FALSE);

        Culture culture = new Culture();
        culture.setId(1L);

        List<MetaDataDTO> messageMetaData = new ArrayList<>();
        MetaDataDTO metaData = new MetaDataDTO();
        metaData.setId(1l);
        metaData.setCategory("Moderate");

        MetaDataDTO metaData2 = new MetaDataDTO();
        metaData2.setId(2l);
        metaData2.setCategory("Moderate");

        messageMetaData.add(metaData);
        messageMetaData.add(metaData2);

        GlucoseLogDTO existingGlucoseLog = new GlucoseLogDTO();
        existingGlucoseLog.setBgTakenOn(new Date());

        when(staticDataService.findCulture(com.mdtlabs.coreplatform.spiceservice.common.Constants.DEFAULT_CULTURE_VALUE)).thenReturn(culture);
        when(fhirServiceApiInterface.getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class))).thenReturn(screeningLog);
        when(staticDataService.getMessageMetaData()).thenReturn(messageMetaData);
        when(fhirServiceApiInterface.getExistingGlucoseLog(any(), any(), any())).thenReturn(existingGlucoseLog);
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);

        assessmentService.createGlucoseLog(assessmentDTO);
        verify(fhirServiceApiInterface).getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class));
        verify(fhirServiceApiInterface).getExistingGlucoseLog(any(), any(), any());
        verify(fhirServiceApiInterface).assessmentCreate(any(), any(), any());

        when(fhirServiceApiInterface.getExistingGlucoseLog(any(), any(), any())).thenReturn(null);
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);
        when(riskAlgorithm.getRiskLevelInAssessmentDbm(any(RiskAlgorithmDTO.class))).thenReturn("High");

        assessmentService.createGlucoseLog(assessmentDTO);
        verify(fhirServiceApiInterface, times(2)).getScreeningLog(any(), any(), any(ScreeningLogRequestDTO.class));
        verify(fhirServiceApiInterface, times(2)).getExistingGlucoseLog(any(), any(), any());

        TestDataProvider.cleanUp();
        commonUtilMockedStatic.close();
    }

    @Test
    void testSavecbsNotifiableConditions() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        List<CBSurveillance> expectedCBSurveillances = createExpectedCBSurveillances(assessmentDTO);

        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName("Test Name");
        householdMemberDTO.setPhoneNumber("123-456-7890");
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(householdMemberDTO);

        assessmentService.savecbsNotifiableConditions(assessmentDTO);

        verify(cbSurveillanceRepository).saveAll(argThat(cbsList -> {
            List<CBSurveillance> actualList = StreamSupport.stream(cbsList.spliterator(), false)
                    .collect(Collectors.toList());
            if (actualList.size() != 7) {
                return false;
            }
            for (int i = 0; i < 7; i++) {
                CBSurveillance expected = expectedCBSurveillances.get(i);
                CBSurveillance actual = actualList.get(i);
                if (expected == null && actual != null) return false;
                if (expected != null && actual == null) return false;
                if (expected != null) {
                    assertEquals(expected.getNotifiableConditions(), actual.getNotifiableConditions());
                    assertEquals(expected.getOtherNotifiableConditions(), actual.getOtherNotifiableConditions());
                    assertEquals(expected.getMemberId(), actual.getMemberId());
                    assertEquals(expected.getChwId(), actual.getChwId());
                    assertEquals(expected.getPeerSupervisorId(), actual.getPeerSupervisorId());
                    assertEquals(expected.getVillageId(), actual.getVillageId());
                }
            }
            return true;
        }));
        TestDataProvider.cleanUp();
    }

    private AssessmentDTO createAssessmentDTO() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        AssessmentDetailsDTO assessmentDetails = new AssessmentDetailsDTO();

        CBSDTO cbsPncNeonatal = new CBSDTO();
        cbsPncNeonatal.setNotifiableConditions(List.of("Condition1", "Condition2"));
        cbsPncNeonatal.setOtherNotifiableConditions("PncNeonatal Notes");

        CBSDTO cbsPncChild = new CBSDTO();
        cbsPncChild.setNotifiableConditions(List.of("Condition3", "Condition4"));
        cbsPncChild.setOtherNotifiableConditions("PncChild Notes");

        CBSDTO cbsFever = new CBSDTO();
        cbsFever.setNotifiableConditions(List.of("Condition5", "Condition6"));
        cbsFever.setOtherNotifiableConditions("Fever Notes");

        CBSDTO cbsDiarrhoea = new CBSDTO();
        cbsDiarrhoea.setNotifiableConditions(List.of("Condition7", "Condition8"));
        cbsDiarrhoea.setOtherNotifiableConditions("Diarrhoea Notes");

        CBSDTO cbsIccmFever = new CBSDTO();
        cbsIccmFever.setNotifiableConditions(List.of("Condition9", "Condition10"));
        cbsIccmFever.setOtherNotifiableConditions("IccmFever Notes");

        CBSDTO cbsAnc = new CBSDTO();
        cbsAnc.setNotifiableConditions(List.of("Condition11", "Condition12"));
        cbsAnc.setOtherNotifiableConditions("Anc Notes");

        CBSDTO cbsDefault = new CBSDTO();
        cbsDefault.setNotifiableConditions(List.of("Condition13", "Condition14"));
        cbsDefault.setOtherNotifiableConditions("Default Notes");

        //Set PNC neonatal
        PncNeonatalDTO pncNeonatal = new PncNeonatalDTO();
        pncNeonatal.setCbs(cbsPncNeonatal);

        //Set PNC child
        PncChildDTO pncChild = new PncChildDTO();
        pncChild.setCbs(cbsPncChild);

        //Set Other Symptoms Fever
        OtherSymptomsDTO otherSymptoms = new OtherSymptomsDTO();
        FeverDTO fever = new FeverDTO();
        fever.setCbs(cbsFever);
        otherSymptoms.setFever(fever);

        //Set ICCM Diarrhoea
        ICCMDTO iccm = new ICCMDTO();
        DiarrhoeaDTO diarrhoea = new DiarrhoeaDTO();
        diarrhoea.setCbs(cbsDiarrhoea);
        iccm.setDiarrhoea(diarrhoea);

        //Set ICCM Fever
        FeverDTO iccmFever = new FeverDTO();
        iccmFever.setCbs(cbsIccmFever);
        iccm.setFever(iccmFever);

        //Set ANC
        AncDTO anc = new AncDTO();
        anc.setCbs(cbsAnc);

        //Set assessment details
        assessmentDetails.setPncNeonatal(pncNeonatal);
        assessmentDetails.setPncChild(pncChild);
        assessmentDetails.setOtherSymptoms(otherSymptoms);
        assessmentDetails.setIccm(iccm);
        assessmentDetails.setAnc(anc);
        assessmentDetails.setCbs(cbsDefault);

        assessmentDTO.setAssessmentDetails(assessmentDetails);

        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setMemberId("memberId");
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setSpiceUserId(123L);
        encounter.setProvenance(provenance);
        assessmentDTO.setEncounter(encounter);
        assessmentDTO.setPeerSupervisorId(456L);
        assessmentDTO.setVillageId("789");

        return assessmentDTO;
    }

    private List<CBSurveillance> createExpectedCBSurveillances(AssessmentDTO assessmentDTO) {
        List<CBSurveillance> expectedCBSurveillances = new ArrayList<>();

        CBSurveillance expectedPncNeonatal = new CBSurveillance();
        expectedPncNeonatal.setNotifiableConditions(List.of("Condition1", "Condition2"));
        expectedPncNeonatal.setOtherNotifiableConditions("PncNeonatal Notes");
        expectedPncNeonatal.setMemberId(Constants.STRING_ONE);
        expectedPncNeonatal.setChwId(123L);
        expectedPncNeonatal.setPeerSupervisorId(456L);
        expectedPncNeonatal.setVillageId(789L);
        expectedCBSurveillances.add(expectedPncNeonatal);

        CBSurveillance expectedPncChild = new CBSurveillance();
        expectedPncChild.setNotifiableConditions(List.of("Condition3", "Condition4"));
        expectedPncChild.setOtherNotifiableConditions("PncChild Notes");
        expectedPncChild.setMemberId(Constants.STRING_ONE);
        expectedPncChild.setChwId(123L);
        expectedPncChild.setPeerSupervisorId(456L);
        expectedPncChild.setVillageId(789L);
        expectedCBSurveillances.add(expectedPncChild);

        CBSurveillance expectedFever = new CBSurveillance();
        expectedFever.setNotifiableConditions(List.of("Condition5", "Condition6"));
        expectedFever.setOtherNotifiableConditions("Fever Notes");
        expectedFever.setMemberId(Constants.STRING_ONE);
        expectedFever.setChwId(123L);
        expectedFever.setPeerSupervisorId(456L);
        expectedFever.setVillageId(789L);
        expectedCBSurveillances.add(expectedFever);

        CBSurveillance expectedDiarrhoea = new CBSurveillance();
        expectedDiarrhoea.setNotifiableConditions(List.of("Condition7", "Condition8"));
        expectedDiarrhoea.setOtherNotifiableConditions("Diarrhoea Notes");
        expectedPncNeonatal.setMemberId(Constants.STRING_ONE);
        expectedDiarrhoea.setChwId(123L);
        expectedDiarrhoea.setPeerSupervisorId(456L);
        expectedDiarrhoea.setVillageId(789L);
        expectedCBSurveillances.add(expectedDiarrhoea);

        CBSurveillance expectedIccmFever = new CBSurveillance();
        expectedIccmFever.setNotifiableConditions(List.of("Condition9", "Condition10"));
        expectedIccmFever.setOtherNotifiableConditions("IccmFever Notes");
        expectedPncNeonatal.setMemberId(Constants.STRING_ONE);
        expectedIccmFever.setChwId(123L);
        expectedIccmFever.setPeerSupervisorId(456L);
        expectedIccmFever.setVillageId(789L);
        expectedCBSurveillances.add(expectedIccmFever);

        CBSurveillance expectedAnc = new CBSurveillance();
        expectedAnc.setNotifiableConditions(List.of("Condition11", "Condition12"));
        expectedAnc.setOtherNotifiableConditions("Anc Notes");
        expectedAnc.setMemberId(Constants.STRING_ONE);
        expectedAnc.setChwId(123L);
        expectedAnc.setPeerSupervisorId(456L);
        expectedAnc.setVillageId(789L);
        expectedCBSurveillances.add(expectedAnc);

        CBSurveillance expectedDefault = new CBSurveillance();
        expectedDefault.setNotifiableConditions(List.of("Condition13", "Condition14"));
        expectedDefault.setOtherNotifiableConditions("Default Notes");
        expectedDefault.setMemberId(Constants.STRING_ONE);
        expectedDefault.setChwId(123L);
        expectedDefault.setPeerSupervisorId(456L);
        expectedDefault.setVillageId(789L);
        expectedCBSurveillances.add(expectedDefault);

        return expectedCBSurveillances;
    }

    @Test
    void testExtractCBSDTOs_nullAssessmentDetails() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        List<CBSDTO> result = ReflectionTestUtils.invokeMethod(assessmentService, "extractCBSDTOs", assessmentDTO);
        assertEquals(Arrays.asList(null, null, null, null, null, null, null), result);
    }

    @Test
    void testMapAssessmentToCBSurveillance_noNotifiableConditions() {
        // Arrange
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        AssessmentDetailsDTO assessmentDetails = assessmentDTO.getAssessmentDetails();

        if (assessmentDetails.getPncNeonatal() != null && assessmentDetails.getPncNeonatal().getCbs() != null) {
            assessmentDetails.getPncNeonatal().getCbs().setNotifiableConditions(null);
        }
        if (assessmentDetails.getPncChild() != null && assessmentDetails.getPncChild().getCbs() != null) {
            assessmentDetails.getPncChild().getCbs().setNotifiableConditions(null);
        }
        if (assessmentDetails.getOtherSymptoms() != null && assessmentDetails.getOtherSymptoms().getFever() != null && assessmentDetails.getOtherSymptoms().getFever().getCbs() != null) {
            assessmentDetails.getOtherSymptoms().getFever().getCbs().setNotifiableConditions(null);
        }
        if (assessmentDetails.getIccm() != null && assessmentDetails.getIccm().getDiarrhoea() != null && assessmentDetails.getIccm().getDiarrhoea().getCbs() != null) {
            assessmentDetails.getIccm().getDiarrhoea().getCbs().setNotifiableConditions(null);
        }
        if (assessmentDetails.getIccm() != null && assessmentDetails.getIccm().getFever() != null && assessmentDetails.getIccm().getFever().getCbs() != null) {
            assessmentDetails.getIccm().getFever().getCbs().setNotifiableConditions(null);
        }
        if (assessmentDetails.getAnc() != null && assessmentDetails.getAnc().getCbs() != null) {
            assessmentDetails.getAnc().getCbs().setNotifiableConditions(null);
        }
        if (assessmentDetails.getCbs() != null) {
            assessmentDetails.getCbs().setNotifiableConditions(null);
        }
        assessmentDTO.setAssessmentDetails(assessmentDetails);

        // Act
        List<CBSurveillance> result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
    }

    @Test
    void testMapAssessmentToCBSurveillance_noEncounter() {
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        assessmentDTO.setEncounter(null);

        List<CBSurveillance> result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        assertNotNull(result);
        for (CBSurveillance cbSurveillance : result) {
            assertEquals(null, cbSurveillance.getMemberId());
            assertEquals(null, cbSurveillance.getChwId());
        }
    }

    @Test
    void testMapAssessmentToCBSurveillance_noHouseholdMember() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(null);

        List<CBSurveillance> result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        assertNotNull(result);
        for (CBSurveillance cbSurveillance : result) {
            assertEquals(null, cbSurveillance.getMemberId());
        }
        TestDataProvider.cleanUp();
    }

    @Test
    @Disabled("no need to give")
    void testMapAssessmentToCBSurveillance_nullOtherNotes() {

        TestDataProvider.init();
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        AssessmentDetailsDTO assessmentDetails = assessmentDTO.getAssessmentDetails();

        if (assessmentDetails.getPncNeonatal() != null && assessmentDetails.getPncNeonatal().getCbs() != null) {
            assessmentDetails.getPncNeonatal().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getPncChild() != null && assessmentDetails.getPncChild().getCbs() != null) {
            assessmentDetails.getPncChild().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getOtherSymptoms() != null && assessmentDetails.getOtherSymptoms().getFever() != null && assessmentDetails.getOtherSymptoms().getFever().getCbs() != null) {
            assessmentDetails.getOtherSymptoms().getFever().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getIccm() != null && assessmentDetails.getIccm().getDiarrhoea() != null && assessmentDetails.getIccm().getDiarrhoea().getCbs() != null) {
            assessmentDetails.getIccm().getDiarrhoea().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getIccm() != null && assessmentDetails.getIccm().getFever() != null && assessmentDetails.getIccm().getFever().getCbs() != null) {
            assessmentDetails.getIccm().getFever().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getAnc() != null && assessmentDetails.getAnc().getCbs() != null) {
            assessmentDetails.getAnc().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getCbs() != null) {
            assessmentDetails.getCbs().setOtherNotifiableConditions(null);
        }
        assessmentDTO.setAssessmentDetails(assessmentDetails);

        List<CBSurveillance> result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        assertNotNull(result);
        for (CBSurveillance cbSurveillance : result) {
            assertEquals(null, cbSurveillance.getOtherNotifiableConditions());
        }
        TestDataProvider.cleanUp();
    }

    @Test
    void testUpdateCbsNotification_Success() {
        Long peerSupervisorId = 1L;
        CBSurveillance cbSurveillance = new CBSurveillance();
        cbSurveillance.setViewed(Constants.BOOLEAN_FALSE);
        List<CBSurveillance> cbSurveillances = Arrays.asList(
                cbSurveillance
        );

        when(cbSurveillanceRepository.findByPeerSupervisorIdAndIsViewedFalse(peerSupervisorId)).thenReturn(cbSurveillances);

        assessmentService.updateCbsNotification(peerSupervisorId);

        for (CBSurveillance updatedSurveillance : cbSurveillances) {
            assertTrue(updatedSurveillance.isViewed());
        }

        verify(cbSurveillanceRepository, times(1)).saveAll(cbSurveillances);
    }

    /**
     * ❌ Test case for handling empty CBSurveillance records.
     */
    @Test
    void testUpdateCbsNotification_DataNotFoundException() {
        Long peerSupervisorId = 1L;

        when(cbSurveillanceRepository.findByPeerSupervisorIdAndIsViewedFalse(peerSupervisorId)).thenReturn(Collections.emptyList());

        DataNotFoundException exception = assertThrows(DataNotFoundException.class, () ->
                assessmentService.updateCbsNotification(peerSupervisorId)
        );

        assertEquals((Integer) 20008, exception.getCode());
        verify(cbSurveillanceRepository, never()).saveAll(anyList());
    }

    @Test
    void testFetchCbsNotification_Success() {
        TestDataProvider.init();
        CBSurveillance cbSurveillance = TestDataProvider.getcbSurveillance();
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        VillageDTO villageDTO = TestDataProvider.getVillage();
        Long peerSupervisorId = 1L;

        when(cbSurveillanceRepository.findByPeerSupervisorIdAndIsViewedFalse(peerSupervisorId))
                .thenReturn(Collections.singletonList(cbSurveillance));

        when(userApiInterface.getUserVillages(any(), any(), eq(100L)))
                .thenReturn(ResponseEntity.ok(userResponseDTO));

        when(adminServiceApiInterface.getVillageByIds(any(), any(), eq(Arrays.asList(200L))))
                .thenReturn(Collections.singletonList(villageDTO));

        Set<CBSNotificationDTO> result = assessmentService.fetchCbsNotification(peerSupervisorId);

        assertNotNull(result);
        assertEquals(1, result.size());
        List<CBSNotificationDTO> cbs = new ArrayList<>(result);
        CBSNotificationDTO notification = cbs.get(0);

        assertEquals("testFirstName  testLastName", notification.getChwName());
        assertEquals("9876543210", notification.getChwPhoneNumber());
        assertEquals("John Doe", notification.getMemberName());
        assertEquals("9876543210", notification.getMemberPhoneNumber());
        assertEquals("Condition 1", notification.getNotifiableConditions().getFirst());
        assertEquals("village1", notification.getVillageName());

        verify(cbSurveillanceRepository, times(1)).findByPeerSupervisorIdAndIsViewedFalse(peerSupervisorId);
        verify(userApiInterface, times(1)).getUserVillages(any(), any(), eq(100L));
        verify(adminServiceApiInterface, times(1)).getVillageByIds(any(), any(), eq(Arrays.asList(200L)));
        TestDataProvider.cleanUp();
    }

    @Test
    void testFetchCbsNotification_NoDataFound() {
        Long peerSupervisorId = 1L;

        when(cbSurveillanceRepository.findByPeerSupervisorIdAndIsViewedFalse(peerSupervisorId))
                .thenReturn(Collections.emptyList());

        Set<CBSNotificationDTO> result = assessmentService.fetchCbsNotification(peerSupervisorId);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(userApiInterface, never()).getUserVillages(any(), any(), anyLong());
        verify(adminServiceApiInterface, never()).getVillageByIds(any(), any(), any());
    }

    @Test
    void createAssessment_ICCM() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setReferralTicketType("ICCM");
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType =  List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType =  List.of(AppointmentType.HH_VISIT);

        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO)).thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(assessmentDTO.getEncounter().getMemberId(),
                referralTicketType, appointmentType, Boolean.FALSE)).thenReturn(callRegisters);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getPregnancyInfo());
        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_RMNCH() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setReferralTicketType("RMNCH");
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType =  List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType =  List.of(AppointmentType.HH_VISIT);

        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO)).thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(assessmentDTO.getEncounter().getMemberId(),
                referralTicketType, appointmentType, Boolean.FALSE)).thenReturn(callRegisters);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getPregnancyInfo());
        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);

        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.ANC);
        assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO(com.mdtlabs.coreplatform.spiceservice.common.Constants.ANC));
        response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);

        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.PNC_MOTHER);
        assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO(com.mdtlabs.coreplatform.spiceservice.common.Constants.PNC_MOTHER));
        response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_CBSFollowUp() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setReferralTicketType("CBS");
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType =  List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType =  List.of(AppointmentType.HH_VISIT);

        //when
        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO)).thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(assessmentDTO.getEncounter().getMemberId(),
                referralTicketType, appointmentType, Boolean.FALSE)).thenReturn(callRegisters);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getPregnancyInfo());

        assessmentDTO.setAssessmentType("ANC");
        assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO("ANC"));
        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

}

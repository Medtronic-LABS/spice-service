package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SmsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.InAppNotificationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.OfflineApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.MetaUtils;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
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
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.CommonLists;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.RiskLevelAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusBatch;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusBatchContextHolder;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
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
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;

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
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private MetaUtils metaUtils;

    @Mock
    private PatientStatusService patientStatusService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private OfflineApiInterface offlineApiInterface;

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
    void testCreateAssessmentWithAfrica() {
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
        when(fhirServiceApiInterface.assessmentCreate(any(), any(), any())).thenReturn(assessmentDTO);
        doNothing().when(customizedModulesService).createCustomizedModules(assessmentDTO.getCustomizedWorkflows(),
                com.mdtlabs.coreplatform.spiceservice.common.Constants.WORKFLOW_ENROLLMENT, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE, com.mdtlabs.coreplatform.spiceservice.common.Constants.STRING_ONE);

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
    void testCreateGlucoseLog() {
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
        // Initialize test data
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = createAssessmentDTO(); // Create a mock AssessmentDTO object

        // Mocking external dependencies
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName("Test Name");
        householdMemberDTO.setPhoneNumber("123-456-7890");
        householdMemberDTO.setId("memberId");
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(householdMemberDTO);

        UserResponseDTO userResponseDTO = new UserResponseDTO();
        userResponseDTO.setFirstName("John");
        userResponseDTO.setMiddleName("Doe");
        userResponseDTO.setLastName("Smith");
        userResponseDTO.setPhoneNumber("987-654-3210");
        userResponseDTO.setCountryCode("+1");
        when(userApiInterface.getUserVillages(any(), any(), any())).thenReturn(ResponseEntity.ok(userResponseDTO));
        when(userApiInterface.getUser(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO.getEncounter().getProvenance().getSpiceUserId()))
                .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));

        ResponseEntity<List<HouseholdMemberDTO>> members = new ResponseEntity<>(List.of(householdMemberDTO), HttpStatus.OK);
        when(fhirServiceApiInterface.getMembers(CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of("memberId")))
                .thenReturn(members);

        // Call the method under test
        List<InAppNotificationDTO> result = assessmentService.savecbsNotifiableConditions(assessmentDTO);

        // Assertions to verify the behavior
        assertNotNull(result.toString(), "Result should not be null");
        assertFalse(result.isEmpty(), "Result should not be empty");

        // Verify the contents of the result
        for (InAppNotificationDTO notification : result) {
            assertNotNull(notification.getFormType());
            assertEquals("CBS", notification.getFormType());
            assertNotNull(notification.getFormData().toString());

            Map<String, Object> surveillance = notification.getFormData();
            assertNotNull(String.valueOf(surveillance.get("memberName")), "Member name should not be null");
            assertEquals("Member name should match expected value", "Test Name", String.valueOf(surveillance.get("memberName")));
            assertEquals("Phone number should match expected value", "123-456-7890", surveillance.get("memberPhoneNumber"));
            assertEquals("Country code should match expected value", "+1", surveillance.get("countryCode"));
            assertEquals("CHW name should match expected value", "John Doe Smith", surveillance.get("chwName"));
            assertEquals("CHW phone number should match expected value", "987-654-3210", surveillance.get("chwPhoneNumber"));
            assertNotNull(String.valueOf(surveillance.get("notifiableConditions")), "Notifiable conditions should not be null");
            assertFalse(String.valueOf(surveillance.get("notifiableConditions")).isEmpty(), "Notifiable conditions should not be empty");
        }
        verify(fhirServiceApiInterface, times(1)).getMembers(CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of("memberId"));

        // Cleanup test data
        TestDataProvider.cleanUp();
    }

    /**
     * UHIS-3051: an assessment without any CBS section must not call fhir-mapper for member
     * details (an empty member-id list became a full-partition RelatedPerson COUNT).
     */
    @Test
    void mapAssessmentToCBSurveillance_noCbsSection_skipsMemberLookup() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentDetails(new AssessmentDetailsDTO());
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setMemberId("memberId");
        assessmentDTO.setEncounter(encounter);

        List<InAppNotificationDTO> result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        assertNotNull(result);
        assertEquals(0, result.size());
        verify(fhirServiceApiInterface, never()).getMembers(any(), any(), anyList());
        verify(userApiInterface, never()).getUser(any(), any(), any());
    }

    @Test
    void fetchMemberDetails_emptyIds_skipsFhirCall() {
        Map<String, HouseholdMemberDTO> fromEmpty = ReflectionTestUtils.invokeMethod(assessmentService, "fetchMemberDetails", List.of());
        Map<String, HouseholdMemberDTO> fromNull = ReflectionTestUtils.invokeMethod(assessmentService, "fetchMemberDetails", (Object) null);

        assertNotNull(fromEmpty);
        assertEquals(0, fromEmpty.size());
        assertNotNull(fromNull);
        assertEquals(0, fromNull.size());
        verify(fhirServiceApiInterface, never()).getMembers(any(), any(), anyList());
    }


    private AssessmentDTO createAssessmentDTO() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        AssessmentDetailsDTO assessmentDetails = new AssessmentDetailsDTO();

        CBSDTO cbsPncNeonatal = new CBSDTO();
        cbsPncNeonatal.setNotifiableConditions(List.of("Condition1", "Condition2"));
        cbsPncNeonatal.setOtherNotifiableConditions("PncNeonatal Notes");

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

    @Test
    void testExtractCBSDTOs_nullAssessmentDetails() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentDetails(new AssessmentDetailsDTO());
        List<CBSDTO> result = ReflectionTestUtils.invokeMethod(assessmentService, "extractCBSDTOs", assessmentDTO);
        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void testMapAssessmentToCBSurveillance_noNotifiableConditions() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        // Arrange
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        AssessmentDetailsDTO assessmentDetails = assessmentDTO.getAssessmentDetails();

        if (assessmentDetails.getPncNeonatal() != null && assessmentDetails.getPncNeonatal().getCbs() != null) {
            assessmentDetails.getPncNeonatal().getCbs().setNotifiableConditions(null);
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
        if (assessmentDetails.getCbs() != null) {
            assessmentDetails.getCbs().setNotifiableConditions(null);
        }
        assessmentDTO.setAssessmentDetails(assessmentDetails);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("memberId");
        when(fhirServiceApiInterface.getMembers(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of("memberId")))
                .thenReturn(new ResponseEntity<>(List.of(householdMemberDTO), HttpStatus.OK));
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        when(userApiInterface.getUser(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO.getEncounter().getProvenance().getSpiceUserId()))
                .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));

        // Act
        List<Map<String, Object>> result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
        // CBS sections without notifiable conditions need no member details (UHIS-3051).
        verify(fhirServiceApiInterface, never()).getMembers(any(), any(), anyList());
        TestDataProvider.cleanUp();
    }

    @Test
    void testMapAssessmentToCBSurveillance_noEncounter() {
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        assessmentDTO.setEncounter(null);

        assertThrows(NullPointerException.class, () -> {
            ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);
        });
    }

    @Test
    void testMapAssessmentToCBSurveillance_noHouseholdMember() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(null);

        assertThrows(NullPointerException.class,
                () -> ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO));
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
        if (assessmentDetails.getOtherSymptoms() != null && assessmentDetails.getOtherSymptoms().getFever() != null && assessmentDetails.getOtherSymptoms().getFever().getCbs() != null) {
            assessmentDetails.getOtherSymptoms().getFever().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getIccm() != null && assessmentDetails.getIccm().getDiarrhoea() != null && assessmentDetails.getIccm().getDiarrhoea().getCbs() != null) {
            assessmentDetails.getIccm().getDiarrhoea().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getIccm() != null && assessmentDetails.getIccm().getFever() != null && assessmentDetails.getIccm().getFever().getCbs() != null) {
            assessmentDetails.getIccm().getFever().getCbs().setOtherNotifiableConditions(null);
        }
        if (assessmentDetails.getCbs() != null) {
            assessmentDetails.getCbs().setOtherNotifiableConditions(null);
        }
        assessmentDTO.setAssessmentDetails(assessmentDetails);

        List<Map<String, Object> > result = ReflectionTestUtils.invokeMethod(assessmentService, "mapAssessmentToCBSurveillance", assessmentDTO);

        assertNotNull(result);
        for (Map<String, Object>  cbSurveillance : result) {
            assertEquals(null, cbSurveillance.get("notifiableConditions"));
        }
        TestDataProvider.cleanUp();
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
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("122");
        when(fhirServiceApiInterface.getMembers(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of("122")))
                .thenReturn(new ResponseEntity<>(List.of(householdMemberDTO), HttpStatus.OK));
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        when(userApiInterface.getUser(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO.getEncounter().getProvenance().getSpiceUserId()))
                .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));
        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    /**
     * UHIS-2713: createAssessment must set up a single per-request {@link PatientStatusBatch} via
     * the ambient {@link PatientStatusBatchContextHolder} and flush it exactly once at the end,
     * rather than each branch separately querying/saving. Also verifies the context is always
     * cleared afterward so it can't leak into whichever request reuses this thread next.
     */
    @Test
    void createAssessment_ICCM_flushesPatientStatusBatchExactlyOnceForTheRightMember() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setReferralTicketType("ICCM");
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType = List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType = List.of(AppointmentType.HH_VISIT);

        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO)).thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(assessmentDTO.getEncounter().getMemberId(),
                referralTicketType, appointmentType, Boolean.FALSE)).thenReturn(callRegisters);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getPregnancyInfo());
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("122");
        when(fhirServiceApiInterface.getMembers(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of("122")))
                .thenReturn(new ResponseEntity<>(List.of(householdMemberDTO), HttpStatus.OK));
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        when(userApiInterface.getUser(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO.getEncounter().getProvenance().getSpiceUserId()))
                .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));

        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(response);
        ArgumentCaptor<PatientStatusBatch> batchCaptor = ArgumentCaptor.forClass(PatientStatusBatch.class);
        verify(patientStatusService, times(1)).flush(batchCaptor.capture());
        Assertions.assertEquals(assessmentDTO.getEncounter().getMemberId(), batchCaptor.getValue().getMemberId());
        Assertions.assertNull(PatientStatusBatchContextHolder.get());
        TestDataProvider.cleanUp();
    }

    /**
     * UHIS-2713 review (P2): if the FHIR assessmentCreate call fails, the patient_status writes
     * that already happened in preAssessmentFollowUp must still be flushed - matching the old
     * behaviour where those writes were already committed to the DB before the FHIR call ran -
     * and the ThreadLocal context must not leak onto the pooled thread for the next request.
     */
    @Test
    void createAssessment_whenFhirCallThrows_stillFlushesBatchAndClearsContext() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setReferralTicketType("ICCM");
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType = List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType = List.of(AppointmentType.HH_VISIT);

        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(assessmentDTO.getEncounter().getMemberId(),
                referralTicketType, appointmentType, Boolean.FALSE)).thenReturn(callRegisters);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getPregnancyInfo());
        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO))
                .thenThrow(new RuntimeException("fhir-mapper unavailable"));

        assertThrows(RuntimeException.class, () -> assessmentService.createAssessment(assessmentDTO));

        ArgumentCaptor<PatientStatusBatch> batchCaptor = ArgumentCaptor.forClass(PatientStatusBatch.class);
        verify(patientStatusService, times(1)).flush(batchCaptor.capture());
        Assertions.assertEquals(assessmentDTO.getEncounter().getMemberId(), batchCaptor.getValue().getMemberId());
        Assertions.assertNull(PatientStatusBatchContextHolder.get());
        TestDataProvider.cleanUp();
    }

    /**
     * UHIS-2713 review (P2): flush() itself failing (e.g. a saveAll error) must not leave the
     * batch on the ThreadLocal - otherwise a later, unrelated request reusing this pooled thread
     * for the same member would silently mutate the stale batch in memory and never persist it.
     */
    @Test
    void createAssessment_whenFlushThrows_stillClearsContext() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setReferralTicketType("ICCM");
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType = List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType = List.of(AppointmentType.HH_VISIT);

        when(fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO)).thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(assessmentDTO.getEncounter().getMemberId(),
                referralTicketType, appointmentType, Boolean.FALSE)).thenReturn(callRegisters);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(TestDataProvider.getPregnancyInfo());
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("122");
        when(fhirServiceApiInterface.getMembers(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of("122")))
                .thenReturn(new ResponseEntity<>(List.of(householdMemberDTO), HttpStatus.OK));
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        when(userApiInterface.getUser(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO.getEncounter().getProvenance().getSpiceUserId()))
                .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));
        doThrow(new RuntimeException("saveAll failed")).when(patientStatusService).flush(any(PatientStatusBatch.class));

        assertThrows(RuntimeException.class, () -> assessmentService.createAssessment(assessmentDTO));

        Assertions.assertNull(PatientStatusBatchContextHolder.get());
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_RMNCH() {
        // Initialize test data and mocks
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        // Create assessment DTO with proper encounter and provenance
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setMemberId("122");
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setSpiceUserId(123L);
        encounter.setProvenance(provenance);
        assessmentDTO.setEncounter(encounter);
        assessmentDTO.setReferralTicketType("RMNCH");

        // Set up test data
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<String> referralTicketType = List.of(assessmentDTO.getReferralTicketType());
        List<AppointmentType> appointmentType = List.of(AppointmentType.HH_VISIT);

        // Mock assessment creation
        when(fhirServiceApiInterface.assessmentCreate(anyString(), anyString(), eq(assessmentDTO)))
            .thenReturn(assessmentDTO);

        // Mock call register repository
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
            assessmentDTO.getEncounter().getMemberId(),
            referralTicketType, 
            appointmentType, 
            Boolean.FALSE))
            .thenReturn(callRegisters);

        // Set up request DTO
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("122");

        // Set up household member
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("122");
        householdMemberDTO.setName("Test Member");
        householdMemberDTO.setPhoneNumber("1234567890");

        // Mock FHIR service calls
        when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), eq(requestDTO)))
            .thenReturn(householdMemberDTO);

        when(fhirServiceApiInterface.getPatientVitals(anyString(), anyString(), eq(requestDTO)))
            .thenReturn(TestDataProvider.getPregnancyInfo());

        // Mock getMembers with proper ResponseEntity
        ResponseEntity<List<HouseholdMemberDTO>> membersResponse = new ResponseEntity<>(
            List.of(householdMemberDTO), 
            HttpStatus.OK
        );
        when(fhirServiceApiInterface.getMembers(
            anyString(), 
            anyString(), 
            any()))  // Use any() for the List parameter to be more flexible
            .thenReturn(membersResponse);

        // Mock user service call
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        userResponseDTO.setFirstName("Test");
        userResponseDTO.setLastName("User");
        userResponseDTO.setPhoneNumber("9876543210");
        when(userApiInterface.getUser(
            anyString(), 
            anyString(), 
            eq(123L)))
            .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));

        // Mock createFollowUp
        FollowUpDTO followUpDTO = new FollowUpDTO();
        when(followUpService.createFollowUp(any(FollowUpDTO.class))).thenReturn(followUpDTO);

        try {
            // Test first assessment creation
            AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);
            Assertions.assertNotNull(response);

            // Test ANC assessment
            assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.ANC);
            assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO(
                com.mdtlabs.coreplatform.spiceservice.common.Constants.ANC));
            response = assessmentService.createAssessment(assessmentDTO);
            Assertions.assertNotNull(response);

            // Test PNC_MOTHER assessment
            assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.PNC_MOTHER);
            assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO(
                com.mdtlabs.coreplatform.spiceservice.common.Constants.PNC_MOTHER));
            response = assessmentService.createAssessment(assessmentDTO);
            Assertions.assertNotNull(response);

            // Verify interactions
            // RMNCH no longer creates REFERRED CallRegisters; HH_VISIT / CBS follow-ups only when applicable
            verify(followUpService, atLeast(2)).createFollowUp(any(FollowUpDTO.class));
            verify(followUpService, atMost(6)).createFollowUp(any(FollowUpDTO.class));
            verify(fhirServiceApiInterface, times(3)).assessmentCreate(anyString(), anyString(), any());

        } finally {
            TestDataProvider.cleanUp();
        }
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
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.MEMBER_ID);
        when(fhirServiceApiInterface.getMembers(anyString(), anyString(), anyList()))
                .thenReturn(new ResponseEntity<>(List.of(householdMemberDTO), HttpStatus.OK));
        UserResponseDTO userResponseDTO = TestDataProvider.getUserResponseDTO();
        when(userApiInterface.getUser(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO.getEncounter().getProvenance().getSpiceUserId()))
                .thenReturn(new ResponseEntity<>(userResponseDTO, HttpStatus.OK));

        assessmentDTO.setAssessmentType("ANC");
        assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO("ANC"));
        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_CommunityReferredNcd_createsScreenedCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(TestConstants.ROLE_PROVIDER);

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.NCD);
        assessmentDTO.setReferralTicketType(com.mdtlabs.coreplatform.spiceservice.common.Constants.NCD);
        assessmentDTO.setPatientStatus(com.mdtlabs.coreplatform.spiceservice.common.Constants.REFERRED);
        assessmentDTO.setAssessmentDetails(new AssessmentDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getSummary().setNextVisitDate(null);
        assessmentDTO.getEncounter().setId("382");
        assessmentDTO.setId("enc-ncd-1");

        when(fhirServiceApiInterface.assessmentCreate(anyString(), anyString(), eq(assessmentDTO)))
                .thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getEncounter().getMemberId(),
                List.of(com.mdtlabs.coreplatform.spiceservice.common.Constants.NCD),
                List.of(AppointmentType.REFERRED, AppointmentType.SCREENED),
                Boolean.FALSE))
                .thenReturn(Collections.emptyList());
        when(followUpService.createFollowUp(any(FollowUpDTO.class))).thenReturn(new FollowUpDTO());
        when(fhirServiceApiInterface.getMembers(anyString(), anyString(), anyList()))
                .thenReturn(new ResponseEntity<>(Collections.emptyList(), HttpStatus.OK));

        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(response);
        ArgumentCaptor<FollowUpDTO> followUpCaptor = ArgumentCaptor.forClass(FollowUpDTO.class);
        verify(followUpService).createFollowUp(followUpCaptor.capture());
        FollowUpDTO created = followUpCaptor.getValue();
        Assertions.assertEquals(AppointmentType.REFERRED, created.getType());
        Assertions.assertEquals(com.mdtlabs.coreplatform.spiceservice.common.Constants.SCREENED, created.getCallType());
        Assertions.assertEquals(com.mdtlabs.coreplatform.spiceservice.common.Constants.REFERRED, created.getPatientStatus());
        Assertions.assertEquals("382", created.getEncounterId());
        verify(patientStatusService).savePatientStatus(assessmentDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_CommunityReferredNcd_alreadyEnrolled_doesNotRecreateReferral() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(TestConstants.ROLE_PROVIDER);

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.NCD);
        assessmentDTO.setReferralTicketType(com.mdtlabs.coreplatform.spiceservice.common.Constants.NCD);
        assessmentDTO.setPatientStatus(com.mdtlabs.coreplatform.spiceservice.common.Constants.REFERRED);
        assessmentDTO.setAssessmentDetails(new AssessmentDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getSummary().setNextVisitDate(null);
        assessmentDTO.getEncounter().setId("383");
        assessmentDTO.setId("enc-ncd-2");

        com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO patientDTO =
                new com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO();
        patientDTO.setIsConfirmDiagnosis(Boolean.TRUE);

        when(fhirServiceApiInterface.assessmentCreate(anyString(), anyString(), eq(assessmentDTO)))
                .thenReturn(assessmentDTO);
        when(fhirServiceApiInterface.getPatientById(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(patientDTO);
        when(fhirServiceApiInterface.getMembers(anyString(), anyString(), anyList()))
                .thenReturn(new ResponseEntity<>(Collections.emptyList(), HttpStatus.OK));

        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(response);
        verify(followUpService, never()).createFollowUp(any(FollowUpDTO.class));
        verify(patientStatusService, never()).savePatientStatus(any(AssessmentDTO.class));
        verify(callRegisterRepository, never()).findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                anyString(), anyList(), anyList(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_CommunityReferredTb_createsReferredCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(TestConstants.ROLE_PROVIDER);

        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.TB);
        assessmentDTO.setReferralTicketType(com.mdtlabs.coreplatform.spiceservice.common.Constants.TB);
        assessmentDTO.setPatientStatus(com.mdtlabs.coreplatform.spiceservice.common.Constants.REFERRED);
        assessmentDTO.setAssessmentDetails(new AssessmentDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getSummary().setNextVisitDate(null);
        assessmentDTO.setId("enc-tb-1");

        when(fhirServiceApiInterface.assessmentCreate(anyString(), anyString(), eq(assessmentDTO)))
                .thenReturn(assessmentDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getEncounter().getMemberId(),
                List.of(com.mdtlabs.coreplatform.spiceservice.common.Constants.TB),
                List.of(AppointmentType.REFERRED, AppointmentType.SCREENED),
                Boolean.FALSE))
                .thenReturn(Collections.emptyList());
        when(followUpService.createFollowUp(any(FollowUpDTO.class))).thenReturn(new FollowUpDTO());
        when(fhirServiceApiInterface.getMembers(anyString(), anyString(), anyList()))
                .thenReturn(new ResponseEntity<>(Collections.emptyList(), HttpStatus.OK));

        AssessmentDTO response = assessmentService.createAssessment(assessmentDTO);

        Assertions.assertNotNull(response);
        ArgumentCaptor<FollowUpDTO> followUpCaptor = ArgumentCaptor.forClass(FollowUpDTO.class);
        verify(followUpService).createFollowUp(followUpCaptor.capture());
        FollowUpDTO created = followUpCaptor.getValue();
        Assertions.assertEquals(AppointmentType.REFERRED, created.getType());
        Assertions.assertNull(created.getCallType());
        TestDataProvider.cleanUp();
    }


    @Test
    void testCreateBpAssessment() {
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
        verify(fhirServiceApiInterface, times(2)).assessmentCreate(any(), any(), any());

        TestDataProvider.cleanUp();
        commonUtilMockedStatic.close();
    }

    // UHIS-3604: /assessment/create returned 500 (NullPointerException on householdMemberDTO.getDateOfBirth())
    // for a CHILDHOOD_VISIT assessment whose encounter.memberId was null, because getHouseholdMemberById
    // returns null on a 0-entry FHIR search instead of throwing. requireHouseholdMember() guards that.

    @Test
    void testRequireHouseholdMember_blankMemberId_throwsBadRequest() {
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> ReflectionTestUtils.invokeMethod(assessmentService, "requireHouseholdMember", ""));
        assertEquals(8002, exception.getCode().intValue());
        verify(fhirServiceApiInterface, never()).getHouseholdMemberById(any(), any(), any());
    }

    @Test
    void testRequireHouseholdMember_memberNotFound_throwsDataNotFound() {
        TestDataProvider.init();
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(null);

        DataNotFoundException exception = assertThrows(DataNotFoundException.class,
                () -> ReflectionTestUtils.invokeMethod(assessmentService, "requireHouseholdMember", "memberId"));
        assertEquals(8003, exception.getCode().intValue());
        TestDataProvider.cleanUp();
    }

    @Test
    void testRequireHouseholdMember_found_returnsMember() {
        TestDataProvider.init();
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setId("memberId");
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(householdMemberDTO);

        HouseholdMemberDTO result = ReflectionTestUtils.invokeMethod(assessmentService, "requireHouseholdMember", "memberId");

        assertNotNull(result);
        assertEquals("memberId", result.getId());
        TestDataProvider.cleanUp();
    }

    @Test
    void testCheckAndCloseRmnchDetails_memberIdNull_throwsBadRequestNotNPE() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setMemberId(null);
        assessmentDTO.setEncounter(encounter);

        assertThrows(BadRequestException.class,
                () -> assessmentService.checkAndCloseRmnchDetails(assessmentDTO));
        verify(fhirServiceApiInterface, never()).getHouseholdMemberById(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void testCheckAndCloseRmnchDetails_memberNotFound_throwsDataNotFoundNotNPE() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = createAssessmentDTO();
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setMemberId("missingMemberId");
        assessmentDTO.setEncounter(encounter);
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(null);

        assertThrows(DataNotFoundException.class,
                () -> assessmentService.checkAndCloseRmnchDetails(assessmentDTO));
        TestDataProvider.cleanUp();
    }

    // UHIS-3604 code review follow-up: drive the actual prod crash path (createAssessment ->
    // preAssessmentFollowUp, referralTicketType=CHILDHOOD_VISIT) rather than only the private
    // helper, and confirm the FHIR write never happens once the guard throws.

    @Test
    void createAssessment_ChildhoodVisit_nullMemberId_throwsBadRequest_doesNotCallAssessmentCreate() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.CHILDHOOD_VISIT);
        assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO(
                com.mdtlabs.coreplatform.spiceservice.common.Constants.CHILDHOOD_VISIT));
        assessmentDTO.getSummary().setNextVisitDate(null);
        assessmentDTO.getEncounter().setMemberId(null);

        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> assessmentService.createAssessment(assessmentDTO));
        assertEquals(8002, exception.getCode().intValue());
        verify(fhirServiceApiInterface, never()).getHouseholdMemberById(any(), any(), any());
        verify(fhirServiceApiInterface, never()).assessmentCreate(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_ChildhoodVisit_memberNotFound_throwsDataNotFound_doesNotCallAssessmentCreate() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentData();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.spiceservice.common.Constants.CHILDHOOD_VISIT);
        assessmentDTO.setAssessmentDetails(TestDataProvider.getAssessmentDetailsDTO(
                com.mdtlabs.coreplatform.spiceservice.common.Constants.CHILDHOOD_VISIT));
        assessmentDTO.getSummary().setNextVisitDate(null);
        assessmentDTO.getEncounter().setMemberId("missingMemberId");
        when(fhirServiceApiInterface.getHouseholdMemberById(any(), any(), any())).thenReturn(null);

        DataNotFoundException exception = assertThrows(DataNotFoundException.class,
                () -> assessmentService.createAssessment(assessmentDTO));
        assertEquals(8003, exception.getCode().intValue());
        verify(fhirServiceApiInterface, never()).assessmentCreate(any(), any(), any());
        TestDataProvider.cleanUp();
    }
}


package com.mdtlabs.coreplatform.spiceservice.medicalreview.service;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BirthHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.IccmResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NCDMedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdMedicalReviewResponse;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MotherDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncMotherMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.impl.MedicalReviewServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * <p>
 * HouseholdServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in HouseholdService class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MedicationServiceTest {
    
    @InjectMocks
    MedicalReviewServiceImpl medicalReviewService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Test
    void createGeneralMedicalReview() {
        //given
        GeneralMedicalReviewDTO generalMedicalReviewDTO = TestDataProvider.getGeneralMedicalReviewDTO();


        //when
        RequestDTO request = new RequestDTO();
        request.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getPregnancyInfo());
        when(fhirServiceApiInterface.createIccmGeneralMedialReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), generalMedicalReviewDTO)).thenReturn(new HashMap<String, String>());

        //then
        Map<String, String> response = medicalReviewService.createGeneralMedicalReview(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);
        
    }

    @Test
    void getGeneralMedicalReviewDetails() {
        //given
        GeneralMedicalReviewSummaryDetailsDTO generalMedicalReviewDTO = TestDataProvider.getGeneralMedicalReviewSummaryDetailsDTO();
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(fhirServiceApiInterface.getIccmGeneralMedialReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(generalMedicalReviewDTO);

        //then
        GeneralMedicalReviewSummaryDetailsDTO response = medicalReviewService.getGeneralMedicalReviewDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void saveSummaryDetails() {
        //given
        GeneralMedicalReviewSummaryDTO generalMedicalReviewDTO = TestDataProvider.getGeneralMedicalReviewSummaryDTO();
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        //when
        when(fhirServiceApiInterface.createMedicalReviewSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(), generalMedicalReviewDTO)).thenReturn(generalMedicalReviewDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                generalMedicalReviewDTO.getMemberId(), List.of(generalMedicalReviewDTO.getCategory()), List.of(AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), Boolean.FALSE
        )).thenReturn(callRegisters);

        //then
        GeneralMedicalReviewSummaryDTO response = medicalReviewService.saveSummaryDetails(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);
        generalMedicalReviewDTO.setNextVisitDate(null);
        response = medicalReviewService.saveSummaryDetails(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);

        generalMedicalReviewDTO.setCategory(Constants.ICCM);
        response = medicalReviewService.saveSummaryDetails(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);

        generalMedicalReviewDTO.setNextVisitDate(Calendar.getInstance().getTime());
        response = medicalReviewService.saveSummaryDetails(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);

        generalMedicalReviewDTO.setCategory(Constants.RMNCH);
        response = medicalReviewService.saveSummaryDetails(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createMedicalReview() {
        //given
        MedicalReviewPregnancyDTO requestDTO = TestDataProvider.getMedicalReviewPregnancyDTO();

        //when
        when(fhirServiceApiInterface.createMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, String>());

        //then
        Map<String, String> response = medicalReviewService.createMedicalReview(requestDTO);
        Assertions.assertNotNull(response);

        PregnancyInfo pregnancyInfo =TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setPncVisitNo(Constants.ONE);
        requestDTO.getEncounter().setVisitNumber(Constants.ONE);
        when(fhirServiceApiInterface.getPatientVitals(any(),
                any(), any())).thenReturn(pregnancyInfo);
        List<CallRegister> callRegisters= List.of(TestDataProvider.getCallRegister());
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                any(), any(), any(), any())).thenReturn(callRegisters);

        response = medicalReviewService.createMedicalReview(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createLabourMotherAndNeonate() {
        //given
        MotherNeonateDTO requestDTO = TestDataProvider.getMotherNeonateDTO();
        MotherDTO motherDTO = new MotherDTO();
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setMemberId("Admin123");
        motherDTO.setEncounter(encounterDetailsDTO);
        requestDTO.setMotherDTO(motherDTO);
        //when
        when(fhirServiceApiInterface.createLabourMotherAndNeonateMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, String>());

        //then
        Map<String, String> response = medicalReviewService.createLabourMotherAndNeonate(requestDTO);
        Assertions.assertNotNull(response);
        
    }

    @Test
    void createICCMUnder2months() {
        //given
        UnderFiveIccmDTO requestDTO = TestDataProvider.getUnderFiveIccmDTO();
        requestDTO.setEncounter(TestDataProvider.getEncounterDetailsDTO());

        //when
        RequestDTO request = new RequestDTO();
        request.setMemberId("122");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getPregnancyInfo());
        when(fhirServiceApiInterface.createICCMUnder2months(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, String>());

        //then
        Map<String, String> response = medicalReviewService.createICCMUnder2months(requestDTO);
        Assertions.assertNotNull(response);
        
    }

    @Test
    void createWeight() {
        //given
        ObservationDTO requestDTO = TestDataProvider.getObservationDTO();

        //when
        when(fhirServiceApiInterface.createWeight(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(requestDTO);

        //then
        ObservationDTO response = medicalReviewService.createWeight(requestDTO);
        Assertions.assertNotNull(response);
        
    }

    @Test
    void getHistory() {
        //given
        MedicalReviewRequestDTO requestDTO = TestDataProvider.getMedicalReviewRequestDTO();
        MedicalReviewHistoryDTO medicalReviewHistoryDTO = TestDataProvider.getMedicalReviewHistoryDTO();
        //when
        when(fhirServiceApiInterface.getMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(medicalReviewHistoryDTO);

        //then
        MedicalReviewHistoryDTO response = medicalReviewService.getHistory(requestDTO);
        Assertions.assertNotNull(response);
        
    }

    @Test
    void getPncHistory() {
        //given
        MedicalReviewRequestDTO requestDTO = TestDataProvider.getMedicalReviewRequestDTO();
        MedicalReviewHistoryDTO medicalReviewHistoryDTO = TestDataProvider.getMedicalReviewHistoryDTO();

        //when
        when(fhirServiceApiInterface.getPncMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(medicalReviewHistoryDTO);
        //then
        MedicalReviewHistoryDTO response = medicalReviewService.getPncHistory(requestDTO);
        Assertions.assertNotNull(response);
        
    }

    @BeforeEach
    void init() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    @AfterEach
    void cleanup() {
        TestDataProvider.cleanUp();
    }

    @Test
    void getBirthHistory() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        BirthHistoryDTO birthHistoryDTO = new BirthHistoryDTO();

        //when
        when(fhirServiceApiInterface.getBirthHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(birthHistoryDTO);
        //then
        BirthHistoryDTO response = medicalReviewService.getBirthHistory(requestDTO);
        Assertions.assertNotNull(response);

    }

    @Test
    void createBp() {
        //given
        ObservationDTO requestDTO = TestDataProvider.getObservationDTO();

        //when
        when(fhirServiceApiInterface.createBp(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(requestDTO);
        //then
        ObservationDTO response = medicalReviewService.createBp(requestDTO);
        Assertions.assertNotNull(response);

    }

    @Test
    void getIccmUnder2MSummary() {
        //given
        MedicalReviewRequestDTO requestDTO = TestDataProvider.getMedicalReviewRequestDTO();

        //when
        when(fhirServiceApiInterface.getIccmUnder2MSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new IccmResponseDTO());

        //then
        IccmResponseDTO response = medicalReviewService.getIccmUnder2MSummary(requestDTO);
        Assertions.assertNotNull(response);

    }

    @Test
    void createICCMUnder5Years() {
        //given
        UnderFiveIccmDTO requestDTO = TestDataProvider.getUnderFiveIccmDTO();
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setMemberId("Admin123");
        requestDTO.setEncounter(encounterDetailsDTO);

        //when
        RequestDTO request = new RequestDTO();
        request.setMemberId("Admin123");
        when(fhirServiceApiInterface.getHouseholdMemberById(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getHouseHoldMember());
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getPregnancyInfo());
        when(fhirServiceApiInterface.createICCMUnder5Years(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, String>());
        //then
        Map<String, String> response = medicalReviewService.createICCMUnder5Years(requestDTO);
        Assertions.assertNotNull(response);

    }

    @Test
    void savePncMedicalReview() {
        //given
        PncMedicalReviewDTO requestDTO = TestDataProvider.getPncMedicalReviewDTO();
        PncMotherMedicalReviewDTO pncMother=new PncMotherMedicalReviewDTO();
        EncounterDetailsDTO encounterDetails = new EncounterDetailsDTO();
        encounterDetails.setVisitNumber(Constants.ONE);
        encounterDetails.setMemberId("Admin12");
        pncMother.setEncounter(encounterDetails);
        requestDTO.setPncMother(pncMother);
        RequestDTO request = new RequestDTO();
        request.setMemberId("Admin12");
        //when
        when(fhirServiceApiInterface.getPatientVitals(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request)).thenReturn(TestDataProvider.getPregnancyInfo());
        when(fhirServiceApiInterface.createPncMedicalReview(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, String>());
        //then
        Map<String, String> response = medicalReviewService.savePncMedicalReview(requestDTO);
        Assertions.assertNotNull(response);

        requestDTO.getPncMother().setIsMotherAlive(Boolean.FALSE);
        List<CallRegister> callRegisters= List.of(TestDataProvider.getCallRegister());
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                any(), any(), any(), any())).thenReturn(callRegisters);
        requestDTO.getPncChild().setIsChildAlive(Boolean.FALSE);
        requestDTO.getPncChild().setEncounter(encounterDetails);
        requestDTO.getPncChild().getEncounter().setPatientId("Admin12");
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(Constants.DISTRICT_ID);
        when(fhirServiceApiInterface.getHouseholdMemberByPatientId(any(),
                any(), any())).thenReturn(householdMemberDTO);
        response = medicalReviewService.savePncMedicalReview(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getIccmUnder5YSummary() {
        //given
        MedicalReviewRequestDTO requestDTO = TestDataProvider.getMedicalReviewRequestDTO();

        //when
        when(fhirServiceApiInterface.getIccmUnder5YSummary(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new IccmResponseDTO());
        //then
        IccmResponseDTO response = medicalReviewService.getIccmUnder5YSummary(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPregnancyMedicalReviewDetails() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();

        //when
        when(fhirServiceApiInterface.getPregnancyMedicalReviewDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new MedicalReviewPregnancySummaryDetailsDTO());
        //then
        MedicalReviewPregnancySummaryDetailsDTO response = medicalReviewService.getPregnancyMedicalReviewDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPNCMedicalReviewDetails() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();

        //when
        when(fhirServiceApiInterface.getPncDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new PncMedicalReviewDTO());
        //then
        PncMedicalReviewDTO response = medicalReviewService.getPNCMedicalReviewDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPatientWeight() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();

        //when
        when(fhirServiceApiInterface.getWeight(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, Double>());
        //then
        Map<String, Double> response = medicalReviewService.getPatientWeight(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPatientBp() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();

        //when
        when(fhirServiceApiInterface.getBp(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new HashMap<String, Double>());
        //then
        Map<String, Double>  response = medicalReviewService.getPatientBp(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getLabourMotherAndNeonateDetails() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();

        //when
        when(fhirServiceApiInterface.getLabourMotherAndNeonateDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new MotherNeonateDTO());
        //then
        MotherNeonateDTO response = medicalReviewService.getLabourMotherAndNeonateDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateConfirmDiagnosis() {
        //given
        ConfirmDiagnosisDTO confirmDiagnosisDTO = TestDataProvider.getConfirmDiagnosisDTO();

        //when
        doNothing().when(fhirServiceApiInterface).updateConfirmDiagnosis(TestConstants.BEARER_TEST, com.mdtlabs.coreplatform.commonservice.common.Constants.CLIENT_SPICE_MOBILE, confirmDiagnosisDTO);

        //then
        medicalReviewService.updateConfirmDiagnosis(confirmDiagnosisDTO);
        verify(fhirServiceApiInterface, atLeastOnce()).updateConfirmDiagnosis(CommonUtil.getAuthToken(), CommonUtil.getClient(), confirmDiagnosisDTO);
    }

    @Test
    void testMedicalReviewCountTest() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        Map<String, Integer> response = Map.of(TestConstants.PRESCRIPTION_DAYS_COMPLETED_COUNT, TestConstants.INT_ONE);

        //when
        when(fhirServiceApiInterface.getMedicalReviewCount(TestConstants.BEARER_TEST, com.mdtlabs.coreplatform.commonservice.common.Constants.CLIENT_SPICE_MOBILE, request)).thenReturn(response);

        //then
        Map<String, Integer> actualResponse = medicalReviewService.getMedicalReviewCount(request);
        assertNotNull(actualResponse);
        assertEquals(TestConstants.INT_ONE, actualResponse.get(TestConstants.PRESCRIPTION_DAYS_COMPLETED_COUNT));

    }

    @Test
    void getNCDMedicalReviewHistory() {
        //given
        MedicalReviewRequestDTO requestDTO = TestDataProvider.getMedicalReviewRequestDTO();

        //when
        when(fhirServiceApiInterface.getNCDMedicalReviewHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new NCDMedicalReviewHistoryDTO());

        //then
        NCDMedicalReviewHistoryDTO response = medicalReviewService.getNCDMedicalReviewHistory(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getNCDMedicalReviewSummaryHistory() {
        //given
        MedicalReviewRequestDTO requestDTO = TestDataProvider.getMedicalReviewRequestDTO();

        //when
        when(fhirServiceApiInterface.getNCDMedicalReviewSummaryHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new NCDMedicalReviewHistoryDTO());

        //then
        NCDMedicalReviewHistoryDTO response = medicalReviewService.getNCDMedicalReviewSummaryHistory(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void testUpdateViewStatus() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();

        //when
        when(fhirServiceApiInterface.updateViewCount(TestConstants.BEARER_TEST,
                com.mdtlabs.coreplatform.commonservice.common.Constants.CLIENT_SPICE_MOBILE, request)).thenReturn(
                Boolean.TRUE);

        //then
        Boolean actualResponse = medicalReviewService.updateViewCount(request);
        assertNotNull(actualResponse);
        assertEquals(Boolean.TRUE, actualResponse);
    }
}

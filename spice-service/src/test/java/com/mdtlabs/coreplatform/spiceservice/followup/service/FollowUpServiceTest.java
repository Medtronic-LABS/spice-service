package com.mdtlabs.coreplatform.spiceservice.followup.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.config.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.impl.FollowUpServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;

/**
 * <p>
 * FollowUpServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in FollowUpService class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FollowUpServiceTest {

    @InjectMocks
    FollowUpServiceImpl followUpService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private CallRegisterDetailRepository callRegisterDetailRepository;

    @Mock
    private PatientStatusService patientStatusService;

    @Mock
    ModelMapper mapper;

    private final ModelMapper delegateModelMapper = new ModelMapper();

    @BeforeEach
    void init() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        lenient().when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());
        lenient().when(mapper.map(any(CallRegister.class), eq(FollowUpDTO.class)))
                .thenAnswer(invocation -> delegateModelMapper.map(invocation.getArgument(0), FollowUpDTO.class));
        lenient().when(mapper.map(any(CallRegisterDetail.class), eq(FollowUpDetailDTO.class)))
                .thenAnswer(invocation -> delegateModelMapper.map(invocation.getArgument(0), FollowUpDetailDTO.class));
    }

    @AfterEach
    void cleanUp() {
        TestDataProvider.cleanUp();
    }

    @Test
    void createFollowUp() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setCallRegisterDetail(null);
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        //when
        when(callRegisterRepository.save(any())).thenReturn(callRegister);
        when(callRegisterDetailRepository.save(callRegisterDetail)).thenReturn(callRegisterDetail);
        when(fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(), CommonUtil.getClient(), referralDetailsDTO)).thenReturn(referralDetailsDTO);
        //then
        FollowUpDTO response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        callRegister.setType(AppointmentType.REFERRED);
        followUpDTO.setType(AppointmentType.REFERRED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(TestConstants.RECOVERED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.ON_TREATMENT);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setType(AppointmentType.MEDICAL_REVIEW);
        callRegister.setType(AppointmentType.MEDICAL_REVIEW);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(TestConstants.RECOVERED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.REFERRED);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setFollowUpDetails(null);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(null);
        response = followUpService.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateFollowUp() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();
        CallRegister callRegister = TestDataProvider.getCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();

        //when
        when(callRegisterRepository.findByIdAndIsDeletedFalse(followUpDTO.getId())).thenReturn(callRegister);
        when(callRegisterRepository.save(any())).thenReturn(callRegister);
        when(callRegisterDetailRepository.save(callRegisterDetail)).thenReturn(callRegisterDetail);
        when(fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(), CommonUtil.getClient(), referralDetailsDTO)).thenReturn(referralDetailsDTO);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(callRegister.getMemberId(),
                List.of(Constants.ICCM), List.of(AppointmentType.HH_VISIT), Boolean.FALSE)).thenReturn(List.of(callRegister));
        doNothing().when(patientStatusService).savePatientStatus(followUpDTO, callRegister);

        //then
        FollowUpDTO response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setFollowUpDetails(null);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(TestConstants.RECOVERED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        callRegister.setType(AppointmentType.REFERRED);
        followUpDTO.setType(AppointmentType.REFERRED);
        followUpDTO.setCurrentPatientStatus(Constants.RECOVERED);
        List<CallRegister> callRegisters = List.of(callRegister);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                any(), any(), any(), any())).thenReturn(callRegisters);
        when(callRegisterRepository.findByIdAndIsDeletedFalse(followUpDTO.getId())).thenReturn(callRegister);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.REFERRED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCalledAt(TestConstants.ONE);
        followUpDTO.setIsWrongNumber(Boolean.TRUE);
        when(callRegisterRepository
                .findByMemberIdAndIsCompletedAndIsDeletedFalse(any(), any())).thenReturn(callRegisters);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        callRegister.setType(AppointmentType.MEDICAL_REVIEW);
        followUpDTO.setType(AppointmentType.MEDICAL_REVIEW);
        followUpDTO.setCurrentPatientStatus(Constants.REFERRED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setCurrentPatientStatus(Constants.RECOVERED);
        response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
        followUpDTO.setId(TestConstants.TWO);
        Assertions.assertThrows(DataNotFoundException.class, () -> followUpService.updateFollowUp(followUpDTO));
        followUpDTO.setId(null);
        Assertions.assertThrows(DataNotAcceptableException.class, () -> followUpService.updateFollowUp(followUpDTO));
    }

    @Test
    void updateFollowUp_NON_COMMUNITY() {
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUpDTO();
        followUpDTO.setId(TestConstants.TWO);
        followUpDTO.setAppType(Constants.NON_COMMUNITY);
        CallRegister oldCallRegister = TestDataProvider.getCallRegister();
        followUpDTO.setFollowUpDetails(TestDataProvider.getFollowUpDetailDTO());
        //when
        when(callRegisterRepository.findById(followUpDTO.getId())).thenReturn(Optional.of(oldCallRegister));
        when(callRegisterRepository.save(oldCallRegister)).thenReturn(oldCallRegister);
        //then
        FollowUpDTO response = followUpService.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getFollowUpList() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.isEmpty());
        Assertions.assertNotNull(response.getFirst().getFollowUpDetails());
        Assertions.assertEquals(1, response.getFirst().getFollowUpDetails().size());
        Assertions.assertEquals(callRegisterDetail.getId(), response.getFirst().getFollowUpDetails().getFirst().getId());
        Assertions.assertEquals("75", response.getFirst().getFollowUpDetails().getFirst().getCalledByUserId());
        verify(callRegisterRepository).findByVillageIds(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void getFollowUpList_filtersToAncPncHhVisitAndNcdReferredOnly() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister ancVisit = buildEligibleAncHhVisitCallRegister();
        CallRegister ncdReferred = buildEligibleNcdReferredCallRegister();
        CallRegister iccmVisit = TestDataProvider.getCallRegister();
        iccmVisit.setId(99L);
        iccmVisit.setEncounterName(Constants.ICCM);

        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(ancVisit, ncdReferred, iccmVisit));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(2, response.size());
        Assertions.assertTrue(response.stream().anyMatch(followUp ->
                AppointmentType.HH_VISIT.equals(followUp.getType())
                        && Constants.ANC.equals(followUp.getEncounterName())));
        Assertions.assertTrue(response.stream().anyMatch(followUp ->
                AppointmentType.REFERRED.equals(followUp.getType())
                        && Constants.NCD.equals(followUp.getEncounterName())));
        Assertions.assertTrue(response.stream().noneMatch(followUp ->
                Constants.ICCM.equalsIgnoreCase(followUp.getEncounterName())));
    }

    @Test
    void getFollowUpList_chcpRole_usesCreatedByInsteadOfVillageIds() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(42L);
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        when(callRegisterRepository.findByCreatedBy(eq(42L), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        verify(callRegisterRepository).findByCreatedBy(eq(42L), any(), any(), any(), any(), any(), any());
        verify(callRegisterRepository, never()).findByVillageIds(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void getFollowUpList_chcpRoleWithoutUserId_fallsBackToVillageScope() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(null);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertTrue(response.isEmpty());
        verify(callRegisterRepository, never()).findByCreatedBy(any(), any(), any(), any(), any(), any(), any());
        verify(callRegisterRepository).findByVillageIds(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void getFollowUpListV2() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIdsV2(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpListV2(requestDTO);

        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.isEmpty());
        Assertions.assertNotNull(response.getFirst().getFollowUpDetails());
        Assertions.assertEquals(1, response.getFirst().getFollowUpDetails().size());
        verify(callRegisterRepository).findByVillageIdsV2(any(), any(), any(), any(), any(), any(), any());
        verify(callRegisterRepository, never()).findByVillageIds(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void getFollowUpListV2_chcpRole_usesCreatedByV2InsteadOfVillageIdsV2() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(42L);
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        when(callRegisterRepository.findByCreatedByV2(eq(42L), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpListV2(requestDTO);

        Assertions.assertEquals(1, response.size());
        verify(callRegisterRepository).findByCreatedByV2(eq(42L), any(), any(), any(), any(), any(), any());
        verify(callRegisterRepository, never()).findByVillageIdsV2(any(), any(), any(), any(), any(), any(), any());
        verify(callRegisterRepository, never()).findByCreatedBy(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void getFollowUpList_usesTwoDayHhVisitAndSixDayReferredWindows() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        followUpService.getFollowUpList(requestDTO);

        ArgumentCaptor<Date> householdVisitDateCaptor = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<Date> referralDateCaptor = ArgumentCaptor.forClass(Date.class);
        verify(callRegisterRepository).findByVillageIds(any(), householdVisitDateCaptor.capture(),
                referralDateCaptor.capture(), any(), any(), any(), any());

        Calendar expectedHhVisit = Calendar.getInstance();
        expectedHhVisit.add(Calendar.DAY_OF_MONTH, Constants.TWO);
        Calendar householdVisit = Calendar.getInstance();
        householdVisit.setTime(householdVisitDateCaptor.getValue());

        Calendar expectedReferral = Calendar.getInstance();
        expectedReferral.add(Calendar.DAY_OF_MONTH, -(Constants.REFERRED_FOLLOWUP_MIN_DAYS + Constants.ONE));
        Calendar referral = Calendar.getInstance();
        referral.setTime(referralDateCaptor.getValue());

        Assertions.assertEquals(expectedHhVisit.get(Calendar.YEAR), householdVisit.get(Calendar.YEAR));
        Assertions.assertEquals(expectedHhVisit.get(Calendar.DAY_OF_YEAR), householdVisit.get(Calendar.DAY_OF_YEAR));
        Assertions.assertEquals(expectedReferral.get(Calendar.YEAR), referral.get(Calendar.YEAR));
        Assertions.assertEquals(expectedReferral.get(Calendar.DAY_OF_YEAR), referral.get(Calendar.DAY_OF_YEAR));
    }

    /**
     * Incremental sync forwards lastSyncTime but drops the isCompleted filter, so the repository can
     * return every currently-due open follow-up regardless of when its row was last written.
     */
    @Test
    void getFollowUpList_incrementalSync_forwardsSyncWindowAndSkipsIsCompletedFilter() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        Date lastSyncTime = dateDaysFromNow(-3);
        requestDTO.setLastSyncTime(lastSyncTime);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        followUpService.getFollowUpList(requestDTO);

        verify(callRegisterRepository).findByVillageIds(any(), any(), any(), any(), eq(lastSyncTime),
                eq(requestDTO.getCurrentSyncTime()), isNull());
    }

    @Test
    void getFollowUpList_fullSync_passesNullLastSyncTimeAndOpenOnlyFilter() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setLastSyncTime(null);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        followUpService.getFollowUpList(requestDTO);

        verify(callRegisterRepository).findByVillageIds(any(), any(), any(), any(), isNull(), any(),
                eq(Boolean.FALSE));
    }

    @Test
    void getFollowUpList_chcpIncrementalSync_forwardsSyncWindowToCreatedByQuery() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(42L);
        Date lastSyncTime = dateDaysFromNow(-3);
        requestDTO.setLastSyncTime(lastSyncTime);
        when(callRegisterRepository.findByCreatedBy(eq(42L), any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        followUpService.getFollowUpList(requestDTO);

        verify(callRegisterRepository).findByCreatedBy(eq(42L), any(), any(), any(), eq(lastSyncTime),
                eq(requestDTO.getCurrentSyncTime()), isNull());
    }

    @Test
    void getFollowUpList_incrementalSync_includesNcdReferredThatBecameEligibleWithoutBeingUpdated() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setLastSyncTime(dateDaysFromNow(-2));
        CallRegister referredNcd = buildNcdReferredCallRegisterDaysAgo(
                Constants.REFERRED_FOLLOWUP_MIN_DAYS + Constants.TWO);
        referredNcd.setUpdatedAt(dateDaysFromNow(-10));
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(referredNcd));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(AppointmentType.REFERRED, response.getFirst().getType());
    }

    @Test
    void getFollowUpList_incrementalSync_includesHhVisitEnteringTwoDayWindowWithoutBeingUpdated() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setLastSyncTime(dateDaysFromNow(-3));
        CallRegister ancVisit = buildEligibleAncHhVisitCallRegister();
        ancVisit.setNextVisitDate(dateDaysFromNow(1));
        ancVisit.setUpdatedAt(dateDaysFromNow(-10));
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(ancVisit));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(AppointmentType.HH_VISIT, response.getFirst().getType());
    }

    @Test
    void getFollowUpList_incrementalSync_stillIncludesRowsUpdatedInsideWindow() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        requestDTO.setLastSyncTime(dateDaysFromNow(-2));
        CallRegister ancVisit = buildEligibleAncHhVisitCallRegister();
        ancVisit.setUpdatedAt(dateDaysFromNow(-1));
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(ancVisit));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
    }

    @Test
    void getFollowUpList_excludesNcdReferredWithinFiveDaysOfEncounter() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister recentNcd = buildEligibleNcdReferredCallRegister();
        Calendar recent = Calendar.getInstance();
        recent.add(Calendar.DAY_OF_MONTH, -2);
        recentNcd.setEncounterDate(recent.getTime());

        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(recentNcd));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getFollowUpList_excludesNcdReferredOnDayFive() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister referredNcd = buildNcdReferredCallRegisterDaysAgo(Constants.REFERRED_FOLLOWUP_MIN_DAYS);
        referredNcd.setCallType(AppointmentType.REFERRED.name());

        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(referredNcd));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getFollowUpList_includesNcdReferredAfterDayFive() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister referredNcd = buildNcdReferredCallRegisterDaysAgo(
                Constants.REFERRED_FOLLOWUP_MIN_DAYS + Constants.ONE);
        referredNcd.setCallType(AppointmentType.REFERRED.name());

        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(referredNcd));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(Collections.emptyList());
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(AppointmentType.REFERRED.name(), response.getFirst().getCallType());
    }

    @Test
    void getFollowUpList_enrichesCalledByUserRoleForShastiyaKormi() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        UserResponseDTO user = new UserResponseDTO();
        user.setId(75L);
        user.setFirstName("Kakina");
        user.setLastName("SK");
        Role shastiyaKormiRole = new Role();
        shastiyaKormiRole.setName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI);
        user.setRoles(Set.of(shastiyaKormiRole));
        when(userServiceApiInterface.getUsersByIds(anyString(), anyString(), eq(List.of(75L))))
                .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(user)));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI,
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserRole());
        Assertions.assertEquals("Kakina SK",
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserFullName());
        Assertions.assertEquals("75",
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserId());
    }

    @Test
    void getFollowUpList_resolvesCallTakersInSingleBatchCall_noPerIdFanout() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();

        CallRegisterDetail detailByUser75 = TestDataProvider.getCallRegisterDetail();
        detailByUser75.setCallRegisterId(callRegister.getId());
        detailByUser75.setCreatedBy(75L);
        CallRegisterDetail detailByUser76 = TestDataProvider.getCallRegisterDetail();
        detailByUser76.setCallRegisterId(callRegister.getId());
        detailByUser76.setCreatedBy(76L);

        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(detailByUser75, detailByUser76));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        UserResponseDTO user75 = new UserResponseDTO();
        user75.setId(75L);
        UserResponseDTO user76 = new UserResponseDTO();
        user76.setId(76L);
        when(userServiceApiInterface.getUsersByIds(anyString(), anyString(), any()))
                .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(user75, user76)));

        followUpService.getFollowUpList(requestDTO);

        // Both distinct call-takers must be resolved in exactly one batch request, never one request per id.
        verify(userServiceApiInterface, times(1)).getUsersByIds(anyString(), anyString(), any());
        verify(userServiceApiInterface, never()).getUser(anyString(), anyString(), any());
    }

    @Test
    void getFollowUpList_enrichesReferralFacilityTypeFromFhir() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        callRegister.setEncounterId("499013");
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds("BearerTest", "mob",
                List.of("499013")))
                .thenReturn(Map.of("499013", "Upazila Health Complex"));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals("Upazila Health Complex", response.get(0).getReferralFacilityType());
        Assertions.assertEquals("499013", response.get(0).getEncounterId());
    }

    @Test
    void getFollowUpList_doesNotCallFhir_whenVillageIdsEmpty() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setVillageIds(Collections.emptyList());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertTrue(response.isEmpty());
        verify(fhirServiceApiInterface, never()).getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any());
        verify(callRegisterRepository, never()).findByVillageIds(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void getFollowUpList_doesNotCallFhir_whenVillageIdsNull() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setVillageIds(null);

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertTrue(response.isEmpty());
        verify(fhirServiceApiInterface, never()).getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any());
    }

    @Test
    void getFollowUpList_skipsEnrichment_whenFhirReturnsEmptyMap() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertNull(response.get(0).getReferralFacilityType());
    }

    @Test
    void getFollowUpList_returnsFollowUps_whenFhirThrowsException() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        doThrow(new RuntimeException("FHIR unavailable"))
                .when(fhirServiceApiInterface)
                .getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertNull(response.get(0).getReferralFacilityType());
        Assertions.assertEquals(TestConstants.STRING_ONE, response.get(0).getEncounterId());
    }

    @Test
    void getFollowUpList_doesNotCallFhir_whenEncounterIdsBlank() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        callRegister.setEncounterId("   ");
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertNull(response.get(0).getReferralFacilityType());
        verify(fhirServiceApiInterface, never()).getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any());
    }

    @Test
    void getFollowUpList_enrichesMultipleFollowUps() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister first = buildEligibleAncHhVisitCallRegister();
        first.setEncounterId("enc-1");
        CallRegister second = buildEligibleAncHhVisitCallRegister();
        second.setId(2L);
        second.setEncounterId("enc-2");
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(first, second));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(
                argThat("BearerTest"::equals),
                argThat("mob"::equals),
                argThat(ids -> ids.size() == 2 && ids.containsAll(List.of("enc-1", "enc-2")))))
                .thenReturn(Map.of("enc-1", "Facility A", "enc-2", "Facility B"));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(2, response.size());
        Assertions.assertEquals("Facility A",
                response.stream().filter(f -> "enc-1".equals(f.getEncounterId())).findFirst().orElseThrow()
                        .getReferralFacilityType());
        Assertions.assertEquals("Facility B",
                response.stream().filter(f -> "enc-2".equals(f.getEncounterId())).findFirst().orElseThrow()
                        .getReferralFacilityType());
    }

    @Test
    void getFollowUpList_returnsEmpty_whenNoCallRegistersFound() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertTrue(response.isEmpty());
        verify(callRegisterDetailRepository, never()).findByCallRegisterIdInAndIsDeletedFalse(any());
        verify(fhirServiceApiInterface, never()).getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any());
    }

    @Test
    void getFollowUpList_usesDefaultRoleNameWhenPresent() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        UserResponseDTO user = new UserResponseDTO();
        user.setFirstName("Nurse");
        user.setLastName("User");
        Role nurseRole = new Role();
        nurseRole.setName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE);
        user.setRoles(Set.of(nurseRole));
        user.setId(75L);
        when(userServiceApiInterface.getUsersByIds(anyString(), anyString(), eq(List.of(75L))))
                .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(user)));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE,
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserRole());
        Assertions.assertEquals("Nurse User",
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserFullName());
    }

    @Test
    void getFollowUpList_doesNotSetRoleWhenUserHasNoRoles() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        UserResponseDTO user = new UserResponseDTO();
        user.setFirstName("NoRole");
        user.setLastName("User");
        user.setRoles(Collections.emptySet());
        user.setId(75L);
        when(userServiceApiInterface.getUsersByIds(anyString(), anyString(), eq(List.of(75L))))
                .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(user)));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertNull(response.getFirst().getFollowUpDetails().getFirst().getCalledByUserRole());
        Assertions.assertEquals("NoRole User",
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserFullName());
    }

    @Test
    void getFollowUpList_doesNotSetFullNameWhenFirstNameAndLastNameBlank() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        UserResponseDTO user = new UserResponseDTO();
        user.setFirstName("   ");
        user.setLastName("   ");
        Role nurseRole = new Role();
        nurseRole.setName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE);
        user.setRoles(Set.of(nurseRole));
        user.setId(75L);
        when(userServiceApiInterface.getUsersByIds(anyString(), anyString(), eq(List.of(75L))))
                .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(user)));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertNull(response.getFirst().getFollowUpDetails().getFirst().getCalledByUserFullName());
        Assertions.assertEquals(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE,
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserRole());
    }

    @Test
    void getFollowUpList_fallsBackToFirstRoleWhenNotInMobileAppRoles() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        UserResponseDTO user = new UserResponseDTO();
        user.setFirstName("Admin");
        user.setLastName("User");
        Role adminRole = new Role();
        adminRole.setName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_DISTRICT_ADMIN);
        user.setRoles(Set.of(adminRole));
        user.setId(75L);
        when(userServiceApiInterface.getUsersByIds(anyString(), anyString(), eq(List.of(75L))))
                .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(user)));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_DISTRICT_ADMIN,
                response.getFirst().getFollowUpDetails().getFirst().getCalledByUserRole());
    }

    @Test
    void getFollowUpList_continuesWhenUserLookupFails() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCreatedBy(75L);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());
        when(userServiceApiInterface.getUser(anyString(), anyString(), eq(75L)))
                .thenThrow(new RuntimeException("user-service unavailable"));

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        FollowUpDetailDTO detail = response.getFirst().getFollowUpDetails().getFirst();
        Assertions.assertEquals("75", detail.getCalledByUserId());
        Assertions.assertNull(detail.getCalledByUserFullName());
        Assertions.assertNull(detail.getCalledByUserRole());
    }

    @Test
    void getFollowUpList_computesAttemptCountsAndSortsDetailsByAttempts() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail firstAttempt = TestDataProvider.getCallRegisterDetail();
        firstAttempt.setId(10L);
        firstAttempt.setCallRegisterId(callRegister.getId());
        firstAttempt.setStatus(CallStatus.UNSUCCESSFUL);
        firstAttempt.setAttempts(1);
        CallRegisterDetail secondAttempt = TestDataProvider.getCallRegisterDetail();
        secondAttempt.setId(11L);
        secondAttempt.setCallRegisterId(callRegister.getId());
        secondAttempt.setStatus(CallStatus.SUCCESSFUL);
        secondAttempt.setAttempts(2);
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(secondAttempt, firstAttempt));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        FollowUpDTO followUp = response.getFirst();
        Assertions.assertEquals(1L, followUp.getSuccessfulAttempts());
        Assertions.assertEquals(1L, followUp.getUnsuccessfulAttempts());
        Assertions.assertEquals(10L, followUp.getFollowUpDetails().get(0).getId());
        Assertions.assertEquals(11L, followUp.getFollowUpDetails().get(1).getId());
    }

    @Test
    void getFollowUpList_skipsEnrichment_whenFhirReturnsNull() {
        RequestDTO requestDTO = buildFollowUpListRequest();
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        when(callRegisterRepository.findByVillageIds(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(callRegister));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(null);

        List<FollowUpDTO> response = followUpService.getFollowUpList(requestDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertNull(response.get(0).getReferralFacilityType());
    }

    @Test
    void getFollowUpsByMemberId_mapsCallHistory() {
        CallRegister callRegister = buildEligibleAncHhVisitCallRegister();
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        when(callRegisterRepository.findByMemberIdAndIsDeletedFalse(TestConstants.STRING_ONE))
                .thenReturn(List.of(callRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(callRegisterDetail));
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpsByMemberId(TestConstants.STRING_ONE);

        Assertions.assertEquals(1, response.size());
        Assertions.assertNotNull(response.getFirst().getFollowUpDetails());
        Assertions.assertEquals(1, response.getFirst().getFollowUpDetails().size());
    }

    @Test
    void getFollowUpsByMemberId_nullMemberId_returnsEmpty() {
        Assertions.assertTrue(followUpService.getFollowUpsByMemberId(null).isEmpty());
    }

    private static RequestDTO buildFollowUpListRequest() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setVillageIds(List.of("123", "234"));
        requestDTO.setCurrentSyncTime(Calendar.getInstance().getTime());
        return requestDTO;
    }

    private static CallRegister buildEligibleAncHhVisitCallRegister() {
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setType(AppointmentType.HH_VISIT);
        callRegister.setEncounterType(Constants.RMNCH);
        callRegister.setEncounterName(Constants.ANC);
        return callRegister;
    }

    private static CallRegister buildEligibleNcdReferredCallRegister() {
        return buildNcdReferredCallRegisterDaysAgo(Constants.REFERRED_FOLLOWUP_MIN_DAYS + Constants.ONE);
    }

    private static Date dateDaysFromNow(int days) {
        return addDays(Calendar.getInstance().getTime(), days);
    }

    private static Date addDays(Date date, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    private static CallRegister buildNcdReferredCallRegisterDaysAgo(int daysSinceEncounter) {
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setId(2L);
        callRegister.setType(AppointmentType.REFERRED);
        callRegister.setEncounterType(Constants.NCD);
        callRegister.setEncounterName(Constants.NCD);
        callRegister.setPatientStatus(Constants.REFERRED);
        callRegister.setEncounterDate(Date.from(Instant.now().minus(daysSinceEncounter, ChronoUnit.DAYS)));
        return callRegister;
    }

    @Test
    void getFollowUpsByMemberId() {
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        when(callRegisterRepository.findByMemberIdAndIsDeletedFalse(TestConstants.STRING_ONE)).thenReturn(callRegisters);
        when(fhirServiceApiInterface.getReferralFacilityTypesByEncounterIds(anyString(), anyString(), any()))
                .thenReturn(Collections.emptyMap());

        List<FollowUpDTO> response = followUpService.getFollowUpsByMemberId(TestConstants.STRING_ONE);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(TestConstants.STRING_ONE, response.getFirst().getEncounterId());
    }

    @Test
    void getFollowUpsByMemberId_blankMemberId_returnsEmpty() {
        Assertions.assertTrue(followUpService.getFollowUpsByMemberId("").isEmpty());
    }

    @Test
    void getFollowUpCriteria() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        ReflectionTestUtils.setField(followUpService, TestConstants.MALARIA_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.DIARRHEA_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.PNEUMONIA_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.MUAC_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.ANC_VISIT_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.PNC_VISIT_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.SUCCESSFUL_CALL_ATTEMPTS, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.UNSUCCESSFUL_CALL_ATTEMPTS, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.ESCALATION_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.REFERRAL_CRITERIA, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(followUpService, TestConstants.CHILD_VISIT_CRITERIA, TestConstants.INT_ONE);
        prepareRetryAttempts(5);

        //then
        FollowUpCriteria response = followUpService.getFollowUpCriteria(requestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(5, response.getScreeningRetryAttempts());
        Assertions.assertEquals(5, response.getMissedVisitRetryAttempts());
        Assertions.assertEquals(3, response.getOverdueRetryAttempts());
        Assertions.assertEquals(5, response.getLostToRetryAttempts());
        Assertions.assertEquals(5, response.getRedRiskRetryAttempts());
    }

    @Test
    void getFollowUpCriteria_ICCM() {
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setAppType(Constants.NON_COMMUNITY);
        FollowUpCriteria response = followUpService.getFollowUpCriteria(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(0, response.getScreeningRetryAttempts());
    }

    @Test
    void testGetScreeningFollowUpPatients_WithSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText("testSearchText");
        Map<String, Object> callRegisterData = new HashMap<>();
        callRegisterData.put(FieldConstants.PATIENT_ID, "patientId1");
        List<Map<String, Object>> callRegisterPatientIds = Collections.singletonList(callRegisterData);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegisterRepository.getScreeningCallRegisterPatientIds(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString()))
                .thenReturn(callRegisterPatientIds);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);
        when(callRegisterRepository.getCallRegisterByPatientIds(anyString(), anyString(), anyBoolean(), anySet()))
                .thenReturn(callRegisters);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getScreeningFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetScreeningFollowUpPatients_WithoutSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText(null);
        Page<Map<String, Object>> callRegistersPage = mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(callRegisters);
        when(callRegisterRepository.getScreeningCallRegister(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(), any(PatientRequestDTO.class)))
                .thenReturn(patientDetailsMap);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getScreeningFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetAssessmentFollowUpPatients_WithSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setDateRange(Constants.FOLLOWUP_DAILY);
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText("testSearchText");
        Map<String, Object> callRegisterData = new HashMap<>();
        callRegisterData.put(FieldConstants.PATIENT_ID, "patientId1");
        List<Map<String, Object>> callRegisterPatientIds = Collections.singletonList(callRegisterData);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegisterRepository.getAssessmentCallRegisterPatientIds(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString()))
                .thenReturn(callRegisterPatientIds);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);
        when(callRegisterRepository.getCallRegisterByPatientIds(anyString(), anyString(), anyBoolean(), anySet()))
                .thenReturn(callRegisters);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getAssessmentFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetAssessmentFollowUpPatients_WithoutSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setDateRange(Constants.DASHBOARD_YESTERDAY);
        patientRequestDTO.setSearchText(null); // Set search text to null
        Page<Map<String, Object>> callRegistersPage = mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(callRegisters);
        when(callRegisterRepository.getAssessmentCallRegister(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(), any(PatientRequestDTO.class)))
                .thenReturn(patientDetailsMap);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getAssessmentFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetLostToFollowUpPatients_WithSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText("testSearchText");
        Map<String, Object> callRegisterData = new HashMap<>();
        callRegisterData.put(FieldConstants.PATIENT_ID, "patientId1");
        List<Map<String, Object>> callRegisterPatientIds = Collections.singletonList(callRegisterData);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegisterRepository.getLostToFollowUpCallRegisterPatientIds(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString()))
                .thenReturn(callRegisterPatientIds);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);
        when(callRegisterRepository.getCallRegisterByPatientIds(anyString(), anyString(), anyBoolean(), anySet()))
                .thenReturn(callRegisters);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getLostToFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetLostToFollowUpPatients_WithoutSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setDateRange(Constants.FOLLOWUP_MONTHLY);
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText(null); // Set search text to null
        Page<Map<String, Object>> callRegistersPage = mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(callRegisters);
        when(callRegisterRepository.getLostToFollowUpCallRegister(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(), any(PatientRequestDTO.class)))
                .thenReturn(patientDetailsMap);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getLostToFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetMedicalReviewFollowUpPatients_WithSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText("testSearchText");
        Map<String, Object> callRegisterData = new HashMap<>();
        callRegisterData.put(FieldConstants.PATIENT_ID, "patientId1");
        List<Map<String, Object>> callRegisterPatientIds = Collections.singletonList(callRegisterData);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegisterRepository.getMedicalReviewFollowUpCallRegisterPatientIds(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString()))
                .thenReturn(callRegisterPatientIds);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);
        when(callRegisterRepository.getCallRegisterByPatientIds(anyString(), anyString(), anyBoolean(), anySet()))
                .thenReturn(callRegisters);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getMedicalReviewFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetMedicalReviewFollowUpPatients_WithoutSearchText() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        patientRequestDTO.setSearchText(null);
        Page<Map<String, Object>> callRegistersPage = mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(callRegisters);
        when(callRegisterRepository.getMedicalReviewFollowUpCallRegister(
                anyString(), anyString(), anyBoolean(), anyList(),
                anyInt(), anyString(), anyString(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(), any(PatientRequestDTO.class)))
                .thenReturn(patientDetailsMap);

        // then
        ResponseListDTO<FollowUpDTO> response = followUpService.getMedicalReviewFollowUpPatients(patientRequestDTO);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertFalse(response.getData().isEmpty());
        Assertions.assertEquals(1, response.getData().size());
    }

    @Test
    void testGetAllCallRegistersByVillages_WithData() {
        // given
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        Page<Map<String, Object>> callRegistersPage = mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(callRegisters);
        when(callRegisterRepository.getAllCallRegisters(
                anyString(), any(), any(), anyList(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);

        // then
        List<FollowUpDTO> followUpList = followUpService.getAllCallRegistersByVillages(patientRequestDTO,
                Constants.SCREENED);
        TestDataProvider.dateUtilCleanUp();
        Assertions.assertNotNull(followUpList);
        Assertions.assertFalse(followUpList.isEmpty());
        Assertions.assertEquals(1, followUpList.size());
    }

    @Test
    void testGetAllCallRegistersByVillages_WithoutData() {
        // given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        Page<Map<String, Object>> callRegistersPage = mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        PatientDetailsDTO patientDetailsDTO = TestDataProvider.getPatientDetailsDTO();
        patientDetailsMap.put("patientId1", patientDetailsDTO);
        List<Map<String, Object>> callRegisters = List.of(TestDataProvider.getCallRegisterDetails());

        // when
        when(callRegistersPage.getContent()).thenReturn(callRegisters);
        when(callRegisterRepository.getAllCallRegisters(
                anyString(), any(), any(), anyList(), any(Pageable.class)))
                .thenReturn(callRegistersPage);

        // then
        List<FollowUpDTO> followUpList = followUpService.getAllCallRegistersByVillages(patientRequestDTO,
                Constants.SCREENED);
        Assertions.assertNotNull(followUpList);
        Assertions.assertTrue(followUpList.isEmpty());
    }

    @Test
    void addCallRegister() {
        CallRegister callRegister = TestDataProvider.getCallRegister();
        boolean updateOldCallRegister = Boolean.TRUE;
        CallRegister oldCallRegister = TestDataProvider.getCallRegister();
        oldCallRegister.setDeleted(Boolean.TRUE);
        oldCallRegister.setIsCompleted(Boolean.TRUE);
        oldCallRegister.setNextBPAssessmentDate(new Date());
        oldCallRegister.setNextBGAssessmentTime(new Date());
        callRegister.setType(AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW);
        callRegister.setType(AppointmentType.ASSESSMENT);
        callRegister.setMemberId(TestConstants.MEMBER_ID);
        callRegister.setNextBPAssessmentDate(new Date());
        callRegister.setNextBGAssessmentTime(new Date());
        List<CallRegister> oldCallRegisters = List.of(oldCallRegister);

        //then
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                callRegister.getMemberId(), callRegister.getType())).thenReturn(oldCallRegisters);
        FollowUpDTO response = followUpService.addCallRegister(callRegister, updateOldCallRegister);
        Assertions.assertNull(response);
        Mockito.verify(callRegisterRepository).findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                callRegister.getMemberId(), callRegister.getType());
    }

    @Test
    void createNcdFollowUp() {

        FollowUpDTO followUpDTO = TestDataProvider.getFollowUpDTO();
        CallRegister oldCallRegister = TestDataProvider.getCallRegister();
        oldCallRegister.setDeleted(Boolean.TRUE);
        oldCallRegister.setIsCompleted(Boolean.TRUE);
        //when
        TestDataProvider.getStaticMock();
        when(callRegisterRepository.save(any())).thenReturn(oldCallRegister);
        //then
        FollowUpDTO response = followUpService.createNcdFollowUp(followUpDTO, true);
        Assertions.assertNotNull(response);
    }

    @Test
    void transferCallRegisters() {
        String patientReference = TestConstants.REFERRED;
        String siteReference = TestConstants.STRING_ONE;
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        //when
        when(callRegisterRepository.findByPatientIdAndIsDeletedFalse(
                patientReference)).thenReturn(callRegisters);
        //then
        followUpService.transferCallRegisters(patientReference, siteReference);
        Mockito.verify(callRegisterRepository).findByPatientIdAndIsDeletedFalse(patientReference);
    }

    @Test
    void deleteNcdCallRegister() {
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUpDTO();
        followUpDTO.setMemberId(TestConstants.MEMBER_ID);
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setIsCompleted(Boolean.FALSE);
        callRegister.setDeleted(Boolean.FALSE);
        List<CallRegister> callRegisters = List.of(callRegister);
        //when
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                followUpDTO.getMemberId(), followUpDTO.getType())).thenReturn(callRegisters);
        //then
        followUpService.deleteNcdCallRegister(followUpDTO);
        Mockito.verify(callRegisterRepository).findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                followUpDTO.getMemberId(), followUpDTO.getType());
        Mockito.verify(callRegisterRepository).saveAll(callRegisters);
        // Should be marked completed only - must remain non-deleted so fetch-synced-data still returns it.
        Assertions.assertTrue(callRegister.getIsCompleted());
        Assertions.assertFalse(callRegister.isDeleted());
    }

    @Test
    void completeReferredCallRegisters() {
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                TestConstants.MEMBER_ID, AppointmentType.REFERRED)).thenReturn(callRegisters);

        followUpService.completeReferredCallRegisters(TestConstants.MEMBER_ID);

        Mockito.verify(callRegisterRepository).findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                TestConstants.MEMBER_ID, AppointmentType.REFERRED);
        Mockito.verify(callRegisterRepository).saveAll(callRegisters);
    }

    @Test
    void getFollowUpPatients() {
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setType(AppointmentType.SCREENED.name());
        patientRequestDTO.setDateRange(Constants.FOLLOWUP_DAILY);

        //when
        TestDataProvider.getDateUtilStaticMock();
        ResponseListDTO<FollowUpDTO> response = followUpService.getFollowUpPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.dateUtilCleanUp();
    }

    @Test
    void getFollowUpPatients_ASSESSMENT() {
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setType(AppointmentType.ASSESSMENT.name());
        patientRequestDTO.setDateRange(Constants.FOLLOWUP_DAILY);

        //when
        TestDataProvider.getDateUtilStaticMock();
        ResponseListDTO<FollowUpDTO> response = followUpService.getFollowUpPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.dateUtilCleanUp();
    }

    @Test
    void getFollowUpPatients_NON_COMMUNITY_MEDICAL_REVIEW() {
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setType(AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.name());
        patientRequestDTO.setDateRange(Constants.FOLLOWUP_DAILY);


        //when
        TestDataProvider.getDateUtilStaticMock();
        ResponseListDTO<FollowUpDTO> response = followUpService.getFollowUpPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.dateUtilCleanUp();
    }

    @Test
    void getFollowUpPatients_LOST_TO_FOLLOW_UP() {
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setType(AppointmentType.LOST_TO_FOLLOW_UP.name());
        patientRequestDTO.setDateRange(Constants.FOLLOWUP_DAILY);


        //when
        TestDataProvider.getDateUtilStaticMock();
        ResponseListDTO<FollowUpDTO> response = followUpService.getFollowUpPatients(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.dateUtilCleanUp();
    }

    @Test
    void updateNcdFollowUp() {
        //given
        FollowUpDTO followUp = TestDataProvider.getFollowUpDTO();
        CallRegister oldCallRegister = TestDataProvider.getCallRegister();

        //when
        when(callRegisterRepository.findByIdAndIsDeletedFalseAndIsCompletedFalse(
                followUp.getId())).thenReturn(oldCallRegister);

        //then
        TestDataProvider.getStaticMock();
        when(callRegisterRepository.save(any())).thenReturn(oldCallRegister);
        FollowUpDTO response = followUpService.updateNcdFollowUp(followUp);
        Assertions.assertNotNull(response);

    }

    @Test
    void updateNcdFollowUp_persistsDetailsInOneSaveAllAndDefersParentSave() {
        //given
        prepareRetryAttempts(3);
        FollowUpDTO followUp = TestDataProvider.getFollowUpDTO();
        followUp.setIsInitiated(Boolean.FALSE);
        followUp.setProvenance(TestDataProvider.getProvenance());
        followUp.setFollowUpDetails(new ArrayList<>(List.of(
                buildNcdFollowUpDetail(CallStatus.UNSUCCESSFUL, TestConstants.ONE.intValue()),
                buildNcdFollowUpDetail(CallStatus.SUCCESSFUL, TestConstants.TWO.intValue()))));
        CallRegister oldCallRegister = TestDataProvider.getCallRegister();
        oldCallRegister.setIsCompleted(Boolean.FALSE);

        //when
        when(callRegisterRepository.findByIdAndIsDeletedFalseAndIsCompletedFalse(followUp.getId()))
                .thenReturn(oldCallRegister);
        when(callRegisterRepository.save(any())).thenReturn(oldCallRegister);
        // saveAll() merges: it hands back managed copies while the inputs stay detached and id-less.
        // The service must map the response from the returned list, not from what it passed in.
        when(callRegisterDetailRepository.saveAll(anyList())).thenAnswer(invocation -> {
            List<CallRegisterDetail> details = invocation.getArgument(0);
            List<CallRegisterDetail> persisted = new ArrayList<>();
            long generatedId = 100L;
            for (CallRegisterDetail detail : details) {
                CallRegisterDetail managedCopy = new CallRegisterDetail();
                managedCopy.setId(++generatedId);
                managedCopy.setCallRegisterId(detail.getCallRegisterId());
                managedCopy.setStatus(detail.getStatus());
                managedCopy.setAttempts(detail.getAttempts());
                persisted.add(managedCopy);
            }
            return persisted;
        });

        //then
        FollowUpDTO response = followUpService.updateNcdFollowUp(followUp);

        Assertions.assertNotNull(response);
        ArgumentCaptor<List<CallRegisterDetail>> captor = ArgumentCaptor.forClass(List.class);
        verify(callRegisterDetailRepository).saveAll(captor.capture());
        verify(callRegisterDetailRepository, never()).save(any());
        Assertions.assertEquals(2, captor.getValue().size());
        Assertions.assertTrue(captor.getValue().stream().allMatch(detail ->
                oldCallRegister.getId().equals(detail.getCallRegisterId())));
        // the parent used to be saved once per detail; it is now saved once before and once after the loop
        verify(callRegisterRepository, times(2)).save(any(CallRegister.class));
        // ids generated by saveAll must reach the response payload
        Assertions.assertEquals(List.of(101L, 102L),
                response.getFollowUpDetails().stream().map(FollowUpDetailDTO::getId).toList());
    }

    @Test
    void updateNcdFollowUp_skipsDetailSaveAndOmitsIdsWhenInitiated() {
        //given
        prepareRetryAttempts(3);
        FollowUpDTO followUp = TestDataProvider.getFollowUpDTO();
        followUp.setIsInitiated(Boolean.TRUE);
        followUp.setProvenance(TestDataProvider.getProvenance());
        followUp.setFollowUpDetails(new ArrayList<>(List.of(
                buildNcdFollowUpDetail(CallStatus.SUCCESSFUL, TestConstants.ONE.intValue()))));
        CallRegister oldCallRegister = TestDataProvider.getCallRegister();
        oldCallRegister.setIsCompleted(Boolean.FALSE);

        //when
        when(callRegisterRepository.findByIdAndIsDeletedFalseAndIsCompletedFalse(followUp.getId()))
                .thenReturn(oldCallRegister);
        when(callRegisterRepository.save(any())).thenReturn(oldCallRegister);

        //then
        FollowUpDTO response = followUpService.updateNcdFollowUp(followUp);

        Assertions.assertNotNull(response);
        verify(callRegisterDetailRepository, never()).saveAll(anyList());
        verify(callRegisterDetailRepository, never()).save(any());
        // nothing was persisted, so the response must still carry details without generated ids
        Assertions.assertEquals(1, response.getFollowUpDetails().size());
        Assertions.assertNull(response.getFollowUpDetails().getFirst().getId());
    }

    @Test
    void createFollowUp_persistsDetailsInOneSaveAll() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();
        followUpDTO.setFollowUpDetails(new ArrayList<>(List.of(
                buildNcdFollowUpDetail(CallStatus.SUCCESSFUL, TestConstants.ONE.intValue()),
                buildNcdFollowUpDetail(CallStatus.UNSUCCESSFUL, TestConstants.TWO.intValue()))));
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setCallRegisterDetail(null);

        //when
        when(callRegisterRepository.save(any())).thenReturn(callRegister);
        when(callRegisterDetailRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        //then
        FollowUpDTO response = followUpService.createFollowUp(followUpDTO);

        Assertions.assertNotNull(response);
        ArgumentCaptor<List<CallRegisterDetail>> captor = ArgumentCaptor.forClass(List.class);
        verify(callRegisterDetailRepository).saveAll(captor.capture());
        verify(callRegisterDetailRepository, never()).save(any());
        verify(callRegisterRepository, times(1)).save(any(CallRegister.class));
        Assertions.assertEquals(2, captor.getValue().size());
        Assertions.assertTrue(captor.getValue().stream().allMatch(detail ->
                callRegister.getId().equals(detail.getCallRegisterId())
                        && followUpDTO.getProvenance().getSpiceUserId().equals(detail.getCreatedBy())
                        && followUpDTO.getProvenance().getSpiceUserId().equals(detail.getUpdatedBy())));
    }

    private FollowUpDetailDTO buildNcdFollowUpDetail(CallStatus status, int attempts) {
        FollowUpDetailDTO followUpDetailDTO = new FollowUpDetailDTO();
        followUpDetailDTO.setStatus(status);
        followUpDetailDTO.setAttempts((long) attempts);
        followUpDetailDTO.setCallDate(new Date());
        followUpDetailDTO.setPatientStatus(TestConstants.ON_TREATMENT);
        return followUpDetailDTO;
    }

    @Test
    void updateCallRegister_savesUnsuccessfulDetailForWrongNumberOfflinePayload() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, false);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, true);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CallRegisterDetailDTO response = followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        CallRegisterDetail savedDetail = detailCaptor.getValue();
        Assertions.assertEquals(CallStatus.UNSUCCESSFUL, savedDetail.getStatus());
        Assertions.assertTrue(savedDetail.getIsWrongNumber());
        Assertions.assertEquals(Constants.WRONG_NUMBER, savedDetail.getReason());
        Assertions.assertEquals("Testing", savedDetail.getOtherReason());
        Assertions.assertEquals(1, savedDetail.getAttempts());
        Assertions.assertEquals(1342L, savedDetail.getCreatedBy());
        Assertions.assertEquals(1342L, savedDetail.getUpdatedBy());
        Assertions.assertEquals(1L, savedDetail.getReferenceId());

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        CallRegister savedRegister = registerCaptor.getValue();
        Assertions.assertEquals(1, savedRegister.getAttempts());
        Assertions.assertEquals(Constants.BOOLEAN_FALSE, savedRegister.getIsInitiated());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, savedRegister.getIsCompleted());
        Assertions.assertNotNull(savedRegister.getCalledAt());

        Assertions.assertEquals(Constants.UN_SUCCESSFUL, response.getStatus());
        Assertions.assertEquals(38L, response.getCallRegisterId());
    }

    @Test
    void updateCallRegister_savesSuccessfulDetail() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(1, true);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.SUCCESSFUL, false);
        request.setSpiceUserId(null);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        CallRegisterDetail savedDetail = detailCaptor.getValue();
        Assertions.assertEquals(CallStatus.SUCCESSFUL, savedDetail.getStatus());
        Assertions.assertFalse(savedDetail.getIsWrongNumber());
        Assertions.assertEquals(2, savedDetail.getAttempts());
        Assertions.assertNull(savedDetail.getUpdatedBy());
        Assertions.assertNotEquals(1342L, savedDetail.getCreatedBy());
    }

    @Test
    void updateCallRegister_defaultsCallDateToCurrentDateWhenMissing() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.SUCCESSFUL, false);
        request.setCallDate(null);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        Assertions.assertNotNull(detailCaptor.getValue().getCallDate());
    }

    @Test
    void updateCallRegister_preservesExplicitCallDate() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.SUCCESSFUL, false);
        Date explicitCallDate = new Date(0L);
        request.setCallDate(explicitCallDate);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        Assertions.assertEquals(explicitCallDate, detailCaptor.getValue().getCallDate());
    }

    @Test
    void updateCallRegister_mapsVisitRejectReasonAliasToReason() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.SUCCESSFUL);
        request.setDuration(0.2843);
        request.setVisitRejectReason("Long Distance");
        request.setOtherVisitRejectReason("Too far from home");
        request.setWrongNumber(false);
        request.setIsWillingToVisitUHC(false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CallRegisterDetailDTO response = followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        Assertions.assertEquals("Long Distance", detailCaptor.getValue().getReason());
        Assertions.assertEquals("Too far from home", detailCaptor.getValue().getOtherReason());
        Assertions.assertEquals("Long Distance", response.getReason());
        Assertions.assertEquals("Too far from home", response.getOtherReason());
    }

    @Test
    void updateCallRegister_mapsUnSuccessfulCallReasonAliasToReason() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.UN_SUCCESSFUL);
        request.setDuration(10.64);
        request.setUnSuccessfulCallReason("Unreachable");
        request.setWrongNumber(false);
        request.setSpiceUserId(6L);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CallRegisterDetailDTO response = followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        Assertions.assertEquals("Unreachable", detailCaptor.getValue().getReason());
        Assertions.assertEquals("Unreachable", response.getReason());
    }

    @Test
    void updateCallRegister_prefersExplicitReasonOverAliases() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.SUCCESSFUL);
        request.setReason("Explicit Reason");
        request.setVisitRejectReason("Long Distance");
        request.setUnSuccessfulCallReason("Unreachable");
        request.setWrongNumber(false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        Assertions.assertEquals("Explicit Reason", detailCaptor.getValue().getReason());
    }

    @Test
    void updateCallRegister_mapsWrongNumberStatusToUnsuccessful() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.WRONG_NUMBER, false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        CallRegisterDetail savedDetail = detailCaptor.getValue();
        Assertions.assertEquals(CallStatus.UNSUCCESSFUL, savedDetail.getStatus());
        Assertions.assertTrue(savedDetail.getIsWrongNumber());

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, registerCaptor.getValue().getIsCompleted());
    }

    @Test
    void updateCallRegister_mapsUnAnsweredStatusToUnsuccessful() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_ANSWERED, false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetail> detailCaptor = ArgumentCaptor.forClass(CallRegisterDetail.class);
        verify(callRegisterDetailRepository).save(detailCaptor.capture());
        Assertions.assertEquals(CallStatus.UNSUCCESSFUL, detailCaptor.getValue().getStatus());
    }

    @Test
    void updateCallRegister_marksCompletedWhenMaxRetryAttemptsReached() {
        prepareRetryAttempts(2);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(1, true);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, registerCaptor.getValue().getIsCompleted());
    }

    @Test
    void updateCallRegister_prefersCallTypeScreenedOverReferredTypeForMaxAttempts() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(2, true);
        callRegister.setType(AppointmentType.REFERRED);
        callRegister.setCallType(Constants.SCREENED);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        Assertions.assertEquals(3, registerCaptor.getValue().getAttempts());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, registerCaptor.getValue().getIsCompleted());
    }

    @Test
    void updateCallRegister_usesFollowUpAttemptsWhenCallTypeBlankAndTypeReferred() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(2, true);
        callRegister.setType(AppointmentType.REFERRED);
        callRegister.setCallType(null);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        Assertions.assertEquals(3, registerCaptor.getValue().getAttempts());
        Assertions.assertNotEquals(Constants.BOOLEAN_TRUE, registerCaptor.getValue().getIsCompleted());
    }

    @Test
    void updateCallRegister_allowsOfflineSyncWhenNotInitiatedWithReferenceId() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, false);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, true);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Assertions.assertDoesNotThrow(() -> followUpService.updateCallRegister(request));
    }

    @Test
    void updateCallRegister_throwsBadRequestWhenCallRegisterIdMissing() {
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setStatus(Constants.UN_SUCCESSFUL);

        Assertions.assertThrows(BadRequestException.class, () -> followUpService.updateCallRegister(request));
    }

    @Test
    void updateCallRegister_throwsBadRequestWhenStatusInvalid() {
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus("INVALID");

        Assertions.assertThrows(BadRequestException.class, () -> followUpService.updateCallRegister(request));
    }

    @Test
    void updateCallRegister_throwsNotFoundWhenCallRegisterMissing() {
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, false);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(null);

        Assertions.assertThrows(DataNotFoundException.class, () -> followUpService.updateCallRegister(request));
    }

    @Test
    void updateCallRegister_marksCompletedAndMarksPatientDeceasedWhenReasonIsDied() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        callRegister.setMemberId("1285");
        callRegister.setPatientId("patient-9");
        callRegister.setType(AppointmentType.MEDICAL_REVIEW);
        callRegister.setCallType(Constants.OVERDUE);
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.SUCCESSFUL);
        request.setVisitRejectReason(Constants.DIED);
        request.setIsWillingToVisitUHC(false);
        request.setWrongNumber(false);
        request.setSpiceUserId(1342L);

        CallRegister otherOpenRegister = new CallRegister();
        otherOpenRegister.setId(99L);
        otherOpenRegister.setMemberId("1285");
        otherOpenRegister.setIsCompleted(Boolean.FALSE);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterRepository.findByMemberIdAndIsCompletedAndIsDeletedFalse("1285", Boolean.FALSE))
                .thenReturn(List.of(otherOpenRegister));
        when(callRegisterRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("org-fhir-42");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), anyLong(), anyLong())).thenReturn(healthFacility);
        doNothing().when(fhirServiceApiInterface)
                .updatePatientDeceased(anyString(), anyString(), any(HouseholdMemberDTO.class));
        doNothing().when(patientStatusService).closePatientStatus(anyString(), any(), anyList(), anyList(),
                any(), any());

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        CallRegister savedRegister = registerCaptor.getValue();
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, savedRegister.getIsCompleted());
        Assertions.assertEquals(InteractionMode.MEMBER_DECEASED, savedRegister.getLastInteractionMode());

        ArgumentCaptor<List<CallRegister>> closedRegistersCaptor = ArgumentCaptor.forClass(List.class);
        verify(callRegisterRepository).saveAll(closedRegistersCaptor.capture());
        Assertions.assertEquals(1, closedRegistersCaptor.getValue().size());
        Assertions.assertEquals(99L, closedRegistersCaptor.getValue().getFirst().getId());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, closedRegistersCaptor.getValue().getFirst().getIsCompleted());

        ArgumentCaptor<HouseholdMemberDTO> memberCaptor = ArgumentCaptor.forClass(HouseholdMemberDTO.class);
        verify(fhirServiceApiInterface).updatePatientDeceased(anyString(), anyString(), memberCaptor.capture());
        Assertions.assertEquals("1285", memberCaptor.getValue().getId());
        Assertions.assertEquals("patient-9", memberCaptor.getValue().getPatientId());
        Assertions.assertEquals(Constants.DIED, memberCaptor.getValue().getDeceasedReason());
        Assertions.assertNotNull(memberCaptor.getValue().getProvenance());
        Assertions.assertEquals(TestConstants.STRING_ONE, memberCaptor.getValue().getProvenance().getUserId());
        Assertions.assertEquals(1342L, memberCaptor.getValue().getProvenance().getSpiceUserId());
        Assertions.assertEquals("org-fhir-42", memberCaptor.getValue().getProvenance().getOrganizationId());

        verify(patientStatusService).closePatientStatus(eq("1285"), eq(1342L), anyList(), anyList(),
                isNull(), isNull());
    }

    @Test
    void updateCallRegister_marksCompletedWhenDiedReasonProvidedExplicitly() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        callRegister.setMemberId("1285");
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.SUCCESSFUL);
        request.setReason(Constants.DIED);
        request.setIsWillingToVisitUHC(false);
        request.setWrongNumber(false);
        request.setSpiceUserId(7L);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterRepository.findByMemberIdAndIsCompletedAndIsDeletedFalse("1285", Boolean.FALSE))
                .thenReturn(Collections.emptyList());
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("org-fhir-42");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), anyLong(), anyLong())).thenReturn(healthFacility);
        doNothing().when(fhirServiceApiInterface)
                .updatePatientDeceased(anyString(), anyString(), any(HouseholdMemberDTO.class));
        doNothing().when(patientStatusService).closePatientStatus(anyString(), any(), anyList(), anyList(),
                any(), any());

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, registerCaptor.getValue().getIsCompleted());
        verify(callRegisterRepository, never()).saveAll(anyList());
        ArgumentCaptor<HouseholdMemberDTO> memberCaptor = ArgumentCaptor.forClass(HouseholdMemberDTO.class);
        verify(fhirServiceApiInterface).updatePatientDeceased(anyString(), anyString(), memberCaptor.capture());
        Assertions.assertEquals("org-fhir-42", memberCaptor.getValue().getProvenance().getOrganizationId());
    }

    @Test
    void updateCallRegister_marksCompletedAndClosesStatusesWhenReasonIsMigrated() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        callRegister.setMemberId("1285");
        callRegister.setPatientId("patient-9");
        callRegister.setType(AppointmentType.MEDICAL_REVIEW);
        callRegister.setCallType(Constants.OVERDUE);
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.SUCCESSFUL);
        request.setReason(Constants.PATIENT_TREATMENT_FROM_OTHER_FACILITY);
        request.setIsWillingToVisitUHC(false);
        request.setWrongNumber(false);
        request.setSpiceUserId(1342L);

        CallRegister otherOpenRegister = new CallRegister();
        otherOpenRegister.setId(99L);
        otherOpenRegister.setMemberId("1285");
        otherOpenRegister.setIsCompleted(Boolean.FALSE);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterRepository.findByMemberIdAndIsCompletedAndIsDeletedFalse("1285", Boolean.FALSE))
                .thenReturn(List.of(otherOpenRegister));
        when(callRegisterRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(patientStatusService).closePatientStatus(anyString(), any(), anyList(), anyList(),
                any(), any());

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        CallRegister savedRegister = registerCaptor.getValue();
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, savedRegister.getIsCompleted());
        Assertions.assertEquals(InteractionMode.MEMBER_MIGRATED, savedRegister.getLastInteractionMode());

        ArgumentCaptor<List<CallRegister>> closedRegistersCaptor = ArgumentCaptor.forClass(List.class);
        verify(callRegisterRepository).saveAll(closedRegistersCaptor.capture());
        Assertions.assertEquals(1, closedRegistersCaptor.getValue().size());
        Assertions.assertEquals(99L, closedRegistersCaptor.getValue().getFirst().getId());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, closedRegistersCaptor.getValue().getFirst().getIsCompleted());
        Assertions.assertEquals(InteractionMode.MEMBER_MIGRATED,
                closedRegistersCaptor.getValue().getFirst().getLastInteractionMode());

        verify(fhirServiceApiInterface, never()).updatePatientDeceased(anyString(), anyString(), any());
        verify(patientStatusService).closePatientStatus(eq("1285"), eq(1342L), anyList(), anyList(),
                isNull(), isNull());
    }

    @Test
    void updateCallRegister_marksCompletedWhenMigratedReasonProvidedViaVisitRejectAlias() {
        prepareRetryAttempts(3);
        setupModelMapperForCallRegister();
        CallRegister callRegister = prepareCallRegisterForUpdate(0, true);
        callRegister.setMemberId("1285");
        CallRegisterDetailDTO request = new CallRegisterDetailDTO();
        request.setCallRegisterId(38L);
        request.setStatus(Constants.SUCCESSFUL);
        request.setVisitRejectReason(Constants.PATIENT_MIGRATED_TO_OTHER_PLACES);
        request.setIsWillingToVisitUHC(false);
        request.setWrongNumber(false);
        request.setSpiceUserId(7L);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterRepository.findByMemberIdAndIsCompletedAndIsDeletedFalse("1285", Boolean.FALSE))
                .thenReturn(Collections.emptyList());
        doNothing().when(patientStatusService).closePatientStatus(anyString(), any(), anyList(), anyList(),
                any(), any());

        followUpService.updateCallRegister(request);

        ArgumentCaptor<CallRegister> registerCaptor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(registerCaptor.capture());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, registerCaptor.getValue().getIsCompleted());
        verify(callRegisterRepository, never()).saveAll(anyList());
        verify(fhirServiceApiInterface, never()).updatePatientDeceased(anyString(), anyString(), any());
        verify(patientStatusService).closePatientStatus(eq("1285"), eq(7L), anyList(), anyList(),
                isNull(), isNull());
        Assertions.assertEquals(InteractionMode.MEMBER_MIGRATED, registerCaptor.getValue().getLastInteractionMode());
    }

    @Test
    void updateCallRegister_throwsNotAcceptableWhenNotInitiatedWithoutReferenceId() {
        CallRegister callRegister = prepareCallRegisterForUpdate(0, false);
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest(Constants.UN_SUCCESSFUL, false);
        request.setReferenceId(null);

        when(callRegisterRepository.findByIdAndIsDeletedFalse(38L)).thenReturn(callRegister);

        Assertions.assertThrows(DataNotAcceptableException.class, () -> followUpService.updateCallRegister(request));
    }

    @Test
    void initiateCallRegister_marksExistingRegisterInitiated() {
        prepareRetryAttempts(5);
        CallRegister existing = prepareCallRegisterForUpdate(0, false);
        existing.setMemberId("1285");
        existing.setVillageId("10");
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);

        PatientDetailsDTO patientDetails = new PatientDetailsDTO();
        patientDetails.setFirstName("AFRUZA");
        patientDetails.setLastName("AKHTER");
        patientDetails.setPhoneNumber("1916959328");

        VillageDTO villageDTO = new VillageDTO();
        villageDTO.setId(10L);
        villageDTO.setChiefdomId(44L);

        when(callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                "1285", List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(List.of(existing));
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> {
            CallRegister saved = invocation.getArgument(0);
            saved.setId(50958L);
            return saved;
        });
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(patientDetails);
        when(adminServiceApiInterface.getVillageByIds(anyString(), anyString(), anyList()))
                .thenReturn(List.of(villageDTO));

        MobileCallRegisterDTO response = followUpService.initiateCallRegister(request);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(captor.capture());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, captor.getValue().getIsInitiated());
        Assertions.assertEquals(TestConstants.ONE, captor.getValue().getUserId());
        Assertions.assertEquals(50958L, response.getId());
        Assertions.assertEquals("AFRUZA", response.getFirstName());
        Assertions.assertEquals("AKHTER", response.getLastName());
        Assertions.assertEquals("1916959328", response.getPhoneNumber());
        Assertions.assertEquals(1285L, response.getPatientTrackId());
        Assertions.assertEquals(44L, response.getUnionId());
        Assertions.assertEquals(Constants.SCREENED, response.getCallType());
    }

    @Test
    void initiateCallRegister_findsExistingRegisterByEncounterId() {
        prepareRetryAttempts(5);
        CallRegister existing = prepareCallRegisterForUpdate(0, false);
        existing.setMemberId("1285");
        existing.setEncounterId("498779");
        existing.setType(AppointmentType.REFERRED);
        existing.setCallType(Constants.SCREENED);
        existing.setVillageId("10");

        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);
        request.setEncounterId("498779");

        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(
                List.of("498779"), List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(List.of(existing));
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> {
            CallRegister saved = invocation.getArgument(0);
            saved.setId(50958L);
            return saved;
        });
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        MobileCallRegisterDTO response = followUpService.initiateCallRegister(request);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(captor.capture());
        CallRegister saved = captor.getValue();
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, saved.getIsInitiated());
        Assertions.assertEquals("498779", saved.getEncounterId());
        Assertions.assertEquals(AppointmentType.REFERRED, saved.getType());
        Assertions.assertEquals("498779", response.getEncounterId());
        verify(callRegisterRepository, never()).findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                anyString(), any(AppointmentType.class));
        verify(callRegisterRepository, never()).findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                anyString(), anyList());
    }

    @Test
    void initiateCallRegister_findsExistingReferredRegisterByMemberWhenEncounterMismatch() {
        prepareRetryAttempts(5);
        CallRegister existing = prepareCallRegisterForUpdate(0, false);
        existing.setMemberId("1285");
        existing.setEncounterId("assessment-id-99");
        existing.setType(AppointmentType.REFERRED);
        existing.setCallType(Constants.SCREENED);
        existing.setVillageId("10");

        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);
        request.setEncounterId("382");

        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(
                List.of("382"), List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                "1285", List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(List.of(existing));
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> {
            CallRegister saved = invocation.getArgument(0);
            saved.setId(50958L);
            return saved;
        });
        PatientDetailsDTO patientDetails = new PatientDetailsDTO();
        patientDetails.setFirstName("AFRUZA");
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(patientDetails);

        MobileCallRegisterDTO response = followUpService.initiateCallRegister(request);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(captor.capture());
        CallRegister saved = captor.getValue();
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, saved.getIsInitiated());
        Assertions.assertEquals(AppointmentType.REFERRED, saved.getType());
        Assertions.assertEquals("382", saved.getEncounterId());
        Assertions.assertEquals(50958L, response.getId());
        verify(fhirServiceApiInterface, never()).getHouseholdMemberById(anyString(), anyString(), any());
    }

    @Test
    void initiateCallRegister_persistsEncounterIdOnNewRegister() {
        prepareRetryAttempts(5);
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);
        request.setEncounterId("498779");

        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setPatientId("999");
        member.setVillageId("10");
        member.setSubVillageId(61L);
        member.setName("AFRUZA AKHTER");
        member.setPhoneNumber("1916959328");

        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(
                List.of("498779"), List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                "1285", List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(Collections.emptyList());
        when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(member);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> {
            CallRegister saved = invocation.getArgument(0);
            saved.setId(50958L);
            return saved;
        });
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(null);

        MobileCallRegisterDTO response = followUpService.initiateCallRegister(request);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(captor.capture());
        Assertions.assertEquals("498779", captor.getValue().getEncounterId());
        Assertions.assertEquals("61", captor.getValue().getVillageId());
        Assertions.assertEquals("498779", response.getEncounterId());
    }

    @Test
    void initiateCallRegister_createsRegisterWhenMissing() {
        prepareRetryAttempts(5);
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);

        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setPatientId("999");
        member.setVillageId("10");
        member.setSubVillageId(61L);
        member.setName("AFRUZA AKHTER");
        member.setPhoneNumber("1916959328");

        when(callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                "1285", List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(Collections.emptyList());
        when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(member);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> {
            CallRegister saved = invocation.getArgument(0);
            saved.setId(50958L);
            return saved;
        });
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(null);

        MobileCallRegisterDTO response = followUpService.initiateCallRegister(request);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(captor.capture());
        CallRegister saved = captor.getValue();
        Assertions.assertEquals("1285", saved.getMemberId());
        Assertions.assertEquals("999", saved.getPatientId());
        Assertions.assertEquals("61", saved.getVillageId());
        Assertions.assertEquals(AppointmentType.SCREENED, saved.getType());
        Assertions.assertEquals(Constants.BOOLEAN_TRUE, saved.getIsInitiated());
        Assertions.assertEquals("AFRUZA", response.getFirstName());
        Assertions.assertEquals("AKHTER", response.getLastName());
    }

    @Test
    void initiateCallRegister_throwsConflictWhenAlreadyInitiated() {
        prepareRetryAttempts(5);
        CallRegister existing = prepareCallRegisterForUpdate(0, true);
        existing.setMemberId("1285");
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);

        when(callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                "1285", List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(List.of(existing));

        Assertions.assertThrows(DataConflictException.class, () -> followUpService.initiateCallRegister(request));
    }

    @Test
    void initiateCallRegister_throwsWhenRetryAttemptsExceeded() {
        prepareRetryAttempts(3);
        CallRegister existing = prepareCallRegisterForUpdate(3, false);
        existing.setMemberId("1285");
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.SCREENED);

        when(callRegisterRepository.findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(
                "1285", List.of(AppointmentType.REFERRED, AppointmentType.SCREENED)))
                .thenReturn(List.of(existing));

        Assertions.assertThrows(DataNotAcceptableException.class, () -> followUpService.initiateCallRegister(request));
    }

    @Test
    void initiateCallRegister_throwsBadRequestForInvalidCallType() {
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType("INVALID_TYPE");

        Assertions.assertThrows(BadRequestException.class, () -> followUpService.initiateCallRegister(request));
    }

    @Test
    void initiateCallRegister_mapsOverdueToMedicalReview() {
        prepareRetryAttempts(5);
        CallRegister existing = prepareCallRegisterForUpdate(0, false);
        existing.setMemberId("1285");
        existing.setType(AppointmentType.MEDICAL_REVIEW);
        MobileCallRegisterDTO request = new MobileCallRegisterDTO();
        request.setPatientTrackId(1285L);
        request.setCallType(Constants.OVERDUE);

        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                "1285", AppointmentType.MEDICAL_REVIEW)).thenReturn(List.of(existing));
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        MobileCallRegisterDTO response = followUpService.initiateCallRegister(request);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository).save(captor.capture());
        Assertions.assertEquals(Constants.OVERDUE, captor.getValue().getCallType());
        Assertions.assertEquals(Constants.OVERDUE, response.getCallType());
        Assertions.assertEquals(AppointmentType.MEDICAL_REVIEW, captor.getValue().getType());
        verify(callRegisterRepository).findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                "1285", AppointmentType.MEDICAL_REVIEW);
    }

    @Test
    void initiateCallRegister_mapsMissedVisitAndLtfToMedicalReview() {
        prepareRetryAttempts(5);
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                "1285", AppointmentType.MEDICAL_REVIEW)).thenReturn(List.of());
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setPatientId("999");
        member.setVillageId("10");
        member.setSubVillageId(61L);
        when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(member);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(invocation -> {
            CallRegister saved = invocation.getArgument(0);
            saved.setId(99L);
            return saved;
        });
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        MobileCallRegisterDTO missedVisitRequest = new MobileCallRegisterDTO();
        missedVisitRequest.setPatientTrackId(1285L);
        missedVisitRequest.setCallType(Constants.MISSED_VISIT);
        followUpService.initiateCallRegister(missedVisitRequest);

        MobileCallRegisterDTO ltfRequest = new MobileCallRegisterDTO();
        ltfRequest.setPatientTrackId(1285L);
        ltfRequest.setCallType(Constants.LTF);
        followUpService.initiateCallRegister(ltfRequest);

        ArgumentCaptor<CallRegister> captor = ArgumentCaptor.forClass(CallRegister.class);
        verify(callRegisterRepository, times(2)).save(captor.capture());
        Assertions.assertTrue(captor.getAllValues().stream()
                .allMatch(register -> AppointmentType.MEDICAL_REVIEW.equals(register.getType())
                        && "61".equals(register.getVillageId())));
        Assertions.assertEquals(Constants.MISSED_VISIT, captor.getAllValues().get(0).getCallType());
        Assertions.assertEquals(Constants.LTF, captor.getAllValues().get(1).getCallType());
    }

    @Test
    void getActiveCallRegister_returnsEnrichedDto() {
        CallRegister active = prepareCallRegisterForUpdate(1, true);
        active.setId(50958L);
        active.setMemberId("1285");
        active.setVillageId("10");
        active.setUserId(TestConstants.ONE);
        active.setCallType(Constants.SCREENED);

        PatientDetailsDTO patientDetails = new PatientDetailsDTO();
        patientDetails.setFirstName("AFRUZA");
        patientDetails.setLastName("AKHTER");
        patientDetails.setPhoneNumber("1916959328");
        VillageDTO villageDTO = new VillageDTO();
        villageDTO.setChiefdomId(44L);

        when(callRegisterRepository.findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(active));
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(patientDetails);
        when(adminServiceApiInterface.getVillageByIds(anyString(), anyString(), anyList()))
                .thenReturn(List.of(villageDTO));

        MobileCallRegisterDTO response = followUpService.getActiveCallRegister();

        Assertions.assertNotNull(response);
        Assertions.assertEquals(50958L, response.getId());
        Assertions.assertEquals(1285L, response.getPatientTrackId());
        Assertions.assertEquals(Constants.SCREENED, response.getCallType());
        Assertions.assertEquals("AFRUZA", response.getFirstName());
        Assertions.assertEquals(44L, response.getUnionId());
    }

    @Test
    void getActiveCallRegister_returnsStoredOverdueCallType() {
        CallRegister active = prepareCallRegisterForUpdate(1, true);
        active.setId(17L);
        active.setMemberId("517");
        active.setUserId(TestConstants.ONE);
        active.setType(AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW);
        active.setCallType(Constants.OVERDUE);

        when(callRegisterRepository.findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(active));
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        MobileCallRegisterDTO response = followUpService.getActiveCallRegister();

        Assertions.assertNotNull(response);
        Assertions.assertEquals(Constants.OVERDUE, response.getCallType());
        Assertions.assertNotEquals(AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW.name(), response.getCallType());
    }

    @Test
    void getActiveCallRegister_fallsBackWhenCallTypeMissing() {
        CallRegister active = prepareCallRegisterForUpdate(1, true);
        active.setId(17L);
        active.setMemberId("517");
        active.setUserId(TestConstants.ONE);
        active.setType(AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW);
        active.setCallType(null);

        when(callRegisterRepository.findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(active));
        when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any(PatientDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        MobileCallRegisterDTO response = followUpService.getActiveCallRegister();

        Assertions.assertEquals(Constants.OVERDUE, response.getCallType());
    }

    @Test
    void getActiveCallRegister_returnsNullWhenNone() {
        when(callRegisterRepository.findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(Collections.emptyList());

        Assertions.assertNull(followUpService.getActiveCallRegister());
    }

    private void prepareRetryAttempts(int screeningRetryAttempts) {
        ReflectionTestUtils.setField(followUpService, "followUpCallAttempts", 5);
        ReflectionTestUtils.setField(followUpService, "screeningRetryAttempts", screeningRetryAttempts);
        ReflectionTestUtils.setField(followUpService, "overdueRetryAttempts", 3);
        ReflectionTestUtils.setField(followUpService, "lostToRetryAttempts", 5);
        ReflectionTestUtils.setField(followUpService, "redRiskRetryAttempts", 5);
        ReflectionTestUtils.setField(followUpService, "missedVisitRetryAttempts", 5);
    }

    private void setupModelMapperForCallRegister() {
        Configuration configuration = mock(Configuration.class);
        when(mapper.getConfiguration()).thenReturn(configuration);
        when(configuration.setMatchingStrategy(any())).thenReturn(configuration);
        when(mapper.map(any(CallRegisterDetailDTO.class), eq(CallRegisterDetail.class))).thenAnswer(invocation -> {
            CallRegisterDetailDTO dto = invocation.getArgument(0);
            CallRegisterDetail detail = new CallRegisterDetail();
            detail.setReason(dto.getReason());
            detail.setOtherReason(dto.getOtherReason());
            detail.setReferenceId(dto.getReferenceId());
            detail.setCallType(dto.getCallType());
            detail.setFollowUpId(dto.getFollowUpId());
            detail.setDuration(dto.getDuration());
            detail.setCallDate(dto.getCallDate());
            return detail;
        });
        when(mapper.map(any(CallRegisterDetail.class), eq(CallRegisterDetailDTO.class))).thenAnswer(invocation -> {
            CallRegisterDetail detail = invocation.getArgument(0);
            CallRegisterDetailDTO dto = new CallRegisterDetailDTO();
            if (detail.getStatus() != null) {
                dto.setStatus(detail.getStatus().name());
            }
            dto.setCallRegisterId(detail.getCallRegisterId());
            dto.setReason(detail.getReason());
            dto.setOtherReason(detail.getOtherReason());
            dto.setWrongNumber(Boolean.TRUE.equals(detail.getIsWrongNumber()));
            dto.setReferenceId(detail.getReferenceId());
            return dto;
        });
    }

    private CallRegister prepareCallRegisterForUpdate(int attempts, boolean isInitiated) {
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setId(38L);
        callRegister.setAttempts(attempts);
        callRegister.setIsInitiated(isInitiated);
        callRegister.setIsCompleted(Boolean.FALSE);
        callRegister.setType(AppointmentType.SCREENED);
        return callRegister;
    }

    private CallRegisterDetailDTO buildCallRegisterDetailRequest(String status, boolean wrongNumber) {
        CallRegisterDetailDTO dto = new CallRegisterDetailDTO();
        dto.setCallRegisterId(38L);
        dto.setStatus(status);
        dto.setCallDate(new Date());
        dto.setDuration(0.04);
        dto.setReason(Constants.WRONG_NUMBER);
        dto.setOtherReason("Testing");
        dto.setWrongNumber(wrongNumber);
        dto.setReferenceId(1L);
        dto.setSpiceUserId(1342L);
        dto.setFollowUpId(38L);
        return dto;
    }
}

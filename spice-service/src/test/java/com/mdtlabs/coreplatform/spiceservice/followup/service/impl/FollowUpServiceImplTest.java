package com.mdtlabs.coreplatform.spiceservice.followup.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FollowUpServiceImplTest {

    @InjectMocks
    private FollowUpServiceImpl followUpService;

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
    private ModelMapper modelMapper;
    @Mock
    private RxBuddyService rxBuddyService;

    @BeforeEach
    void setUp() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any())).thenReturn(List.of());
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @Test
    void wrongNumberStaysUnsetWhenMissingAndParsesWhenPresent() {
        assertNull(screenedFollowUp(null).getIsWrongNumber());
        assertTrue(screenedFollowUp(Boolean.TRUE).getIsWrongNumber());
        assertFalse(screenedFollowUp(Boolean.FALSE).getIsWrongNumber());
        assertTrue(screenedFollowUp("true").getIsWrongNumber());
    }

    private FollowUpDTO screenedFollowUp(Object isWrongNumber) {
        TestDataProvider.initDateUtil();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSiteId("testSiteId");
        Page<Map<String, Object>> callRegistersPage = org.mockito.Mockito.mock(Page.class);
        Map<String, PatientDetailsDTO> patientDetailsMap = new HashMap<>();
        patientDetailsMap.put("patientId1", TestDataProvider.getPatientDetailsDTO());
        Map<String, Object> callRegister = TestDataProvider.getCallRegisterDetails();
        callRegister.put("is_wrong_number", isWrongNumber);

        TestDataProvider.getDateUtilStaticMock();
        when(callRegistersPage.getContent()).thenReturn(List.of(callRegister));
        when(callRegisterRepository.getAllCallRegisters(anyString(), any(), any(), anyList(), any(Pageable.class)))
                .thenReturn(callRegistersPage);
        when(fhirServiceApiInterface.getPatientNcdListBySearchText(anyString(), anyString(),
                any(PatientRequestDTO.class))).thenReturn(patientDetailsMap);

        List<FollowUpDTO> followUpList = followUpService.getAllCallRegistersByVillages(patientRequestDTO,
                Constants.SCREENED);
        TestDataProvider.dateUtilCleanUp();
        assertEquals(1, followUpList.size());
        return followUpList.get(0);
    }

    // ---- updateCallRegister: Died path ----

    private static final Long REGISTER_ID = 11L;
    private static final String MEMBER_ID = "member-1";

    private CallRegister initiatedRegister() {
        CallRegister register = new CallRegister();
        register.setId(REGISTER_ID);
        register.setMemberId(MEMBER_ID);
        register.setPatientId("patient-1");
        register.setIsInitiated(Boolean.TRUE);
        register.setIsCompleted(Boolean.FALSE);
        register.setAttempts(0);
        return register;
    }

    private CallRegisterDetailDTO diedRequest(Long upazilaId) {
        CallRegisterDetailDTO dto = new CallRegisterDetailDTO();
        dto.setCallRegisterId(REGISTER_ID);
        dto.setStatus(Constants.SUCCESSFUL);
        dto.setReason(Constants.DIED);
        dto.setUpazilaId(upazilaId);
        return dto;
    }

    private void stubRegisterPersistence(CallRegister register) {
        when(callRegisterRepository.findByIdAndIsDeletedFalse(REGISTER_ID)).thenReturn(register);
        when(callRegisterRepository.save(any(CallRegister.class))).thenAnswer(inv -> inv.getArgument(0));
        when(callRegisterRepository.findByMemberIdAndIsCompletedAndIsDeletedFalse(anyString(), any()))
                .thenReturn(new ArrayList<>());
        when(callRegisterDetailRepository.save(any(CallRegisterDetail.class))).thenAnswer(inv -> inv.getArgument(0));
        org.modelmapper.config.Configuration mapperConfiguration =
                org.mockito.Mockito.mock(org.modelmapper.config.Configuration.class);
        when(modelMapper.getConfiguration()).thenReturn(mapperConfiguration);
        CallRegisterDetail mappedDetail = new CallRegisterDetail();
        CallRegisterDetailDTO mappedDto = new CallRegisterDetailDTO();
        when(modelMapper.map(any(CallRegisterDetailDTO.class), org.mockito.ArgumentMatchers.eq(CallRegisterDetail.class)))
                .thenReturn(mappedDetail);
        when(modelMapper.map(any(CallRegisterDetail.class), org.mockito.ArgumentMatchers.eq(CallRegisterDetailDTO.class)))
                .thenReturn(mappedDto);
    }

    @Test
    void died_withUpazila_scopesFhirCallThenClearsScope() {
        CallRegister register = initiatedRegister();
        stubRegisterPersistence(register);
        List<Long> scopeSeenByFhirCall = new ArrayList<>();
        doAnswer(inv -> {
            scopeSeenByFhirCall.add(UpazilaScopeContextHolder.get());
            return null;
        }).when(fhirServiceApiInterface).updatePatientDeceased(any(), any(), any(HouseholdMemberDTO.class));

        followUpService.updateCallRegister(diedRequest(42L));

        assertEquals(List.of(42L), scopeSeenByFhirCall);
        assertNull(UpazilaScopeContextHolder.get());
        verify(callRegisterRepository).save(register);
        assertTrue(register.getIsCompleted());
        assertFalse(register.getIsInitiated());
    }

    @Test
    void died_withoutUpazila_stillUpdatesFhirWithNoScope() {
        stubRegisterPersistence(initiatedRegister());
        List<Long> scopeSeenByFhirCall = new ArrayList<>();
        doAnswer(inv -> {
            scopeSeenByFhirCall.add(UpazilaScopeContextHolder.get());
            return null;
        }).when(fhirServiceApiInterface).updatePatientDeceased(any(), any(), any(HouseholdMemberDTO.class));

        followUpService.updateCallRegister(diedRequest(null));

        assertEquals(1, scopeSeenByFhirCall.size());
        assertNull(scopeSeenByFhirCall.get(0));
    }

    @Test
    void died_fhirFailure_clearsScopeAndLeavesRegisterOpen() {
        CallRegister register = initiatedRegister();
        stubRegisterPersistence(register);
        doThrow(new IllegalStateException("fhir down")).when(fhirServiceApiInterface)
                .updatePatientDeceased(any(), any(), any(HouseholdMemberDTO.class));

        CallRegisterDetailDTO failingRequest = diedRequest(42L);
        assertThrows(IllegalStateException.class, () -> followUpService.updateCallRegister(failingRequest));

        assertNull(UpazilaScopeContextHolder.get());
        verify(callRegisterRepository, never()).save(any(CallRegister.class));
        verify(callRegisterDetailRepository, never()).save(any(CallRegisterDetail.class));
        verify(patientStatusService, never()).closePatientStatus(any(), any(), any(), any(), any(), any());
    }

    @Test
    void died_retryAfterFhirFailure_succeedsInsteadOfNotInitiated() {
        CallRegister register = initiatedRegister();
        stubRegisterPersistence(register);
        doThrow(new IllegalStateException("fhir down")).doNothing().when(fhirServiceApiInterface)
                .updatePatientDeceased(any(), any(), any(HouseholdMemberDTO.class));

        CallRegisterDetailDTO failingRequest = diedRequest(42L);
        assertThrows(IllegalStateException.class, () -> followUpService.updateCallRegister(failingRequest));
        CallRegisterDetailDTO response = followUpService.updateCallRegister(diedRequest(42L));

        assertEquals(REGISTER_ID, response.getCallRegisterId());
        verify(callRegisterRepository).save(register);
        assertTrue(register.getIsCompleted());
    }

    @Test
    void died_alreadyRecorded_isIdempotentAndDoesNotTouchFhirAgain() {
        CallRegister register = initiatedRegister();
        register.setIsInitiated(Boolean.FALSE);
        register.setIsCompleted(Boolean.TRUE);
        register.setAttempts(1);
        register.setLastInteractionMode(
                com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode.MEMBER_DECEASED);
        stubRegisterPersistence(register);

        CallRegisterDetailDTO response = followUpService.updateCallRegister(diedRequest(42L));

        assertEquals(REGISTER_ID, response.getCallRegisterId());
        verify(fhirServiceApiInterface, never()).updatePatientDeceased(any(), any(), any(HouseholdMemberDTO.class));
        verify(callRegisterRepository, never()).save(any(CallRegister.class));
        verify(callRegisterDetailRepository, never()).save(any(CallRegisterDetail.class));
    }

    @Test
    void nonDiedCall_keepsExistingBehaviourAndNeverCallsFhir() {
        CallRegister register = initiatedRegister();
        stubRegisterPersistence(register);
        CallRegisterDetailDTO request = diedRequest(42L);
        request.setReason("No answer");

        followUpService.updateCallRegister(request);

        verify(fhirServiceApiInterface, never()).updatePatientDeceased(any(), any(), any(HouseholdMemberDTO.class));
        verify(callRegisterRepository).save(register);
        assertNull(UpazilaScopeContextHolder.get());
    }

    @Test
    void notInitiatedRegister_stillRejectedForNonDiedRetry() {
        CallRegister register = initiatedRegister();
        register.setIsInitiated(Boolean.FALSE);
        stubRegisterPersistence(register);
        CallRegisterDetailDTO request = diedRequest(null);
        request.setReason("No answer");

        assertThrows(DataNotAcceptableException.class, () -> followUpService.updateCallRegister(request));
    }
}

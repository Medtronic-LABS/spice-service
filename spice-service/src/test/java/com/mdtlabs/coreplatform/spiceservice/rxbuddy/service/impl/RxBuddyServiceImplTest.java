package com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.impl;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddy;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddyFollowUp;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.mapper.RxBuddyMapper;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository.RxBuddyFollowUpRepository;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository.RxBuddyRepository;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RxBuddyServiceImplTest {

    @InjectMocks
    private RxBuddyServiceImpl rxBuddyService;

    @Mock
    private RxBuddyRepository rxBuddyRepository;

    @Mock
    private RxBuddyFollowUpRepository rxBuddyFollowUpRepository;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private RxBuddyMapper rxBuddyMapper;

    @Mock
    private RxBuddyService self;

    @Test
    void createRxBuddy() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        RxBuddy rxBuddy = TestDataProvider.getRxBuddy();
        RxBuddyDTO rxBuddyDTO = TestDataProvider.getRxBuddyDTO();
        RxBuddyDTO.RegistryDTO registryDTO = new RxBuddyDTO.RegistryDTO();
        registryDTO.setProvenance(provenanceDTO);
        registryDTO.setNextVisitDate(new Date());
        rxBuddyDTO.setRegistry(registryDTO);
        rxBuddyDTO.setPatientId(TestConstants.STRING_ONE);
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUpDTO();
        CallRegister callRegister = TestDataProvider.getCallRegister();
        List<CallRegister> callRegisters = List.of(callRegister);

        //when
        when(rxBuddyMapper.toEntity(rxBuddyDTO)).thenReturn(rxBuddy);
        when(rxBuddyRepository.save(rxBuddy)).thenReturn(rxBuddy);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                rxBuddyDTO.getPatientMemberId(),
                List.of(Constants.RX_BUDDY), List.of(AppointmentType.HH_VISIT), Boolean.FALSE)
        ).thenReturn(callRegisters);
        when(callRegisterRepository.saveAll(callRegisters)).thenReturn(callRegisters);
        when(followUpService.createFollowUp(followUpDTO)).thenReturn(followUpDTO);
        when(rxBuddyMapper.toDto(rxBuddy)).thenReturn(rxBuddyDTO);

        //then
        RxBuddyDTO response = rxBuddyService.createRxBuddy(rxBuddyDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.STRING_ONE, response.getVillageId());
        verify(callRegisterRepository).saveAll(callRegisters);
        verify(callRegisterRepository, never()).save(any());
    }

    @Test
    void getRxBuddies() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        RxBuddy rxBuddy = TestDataProvider.getRxBuddy();
        RxBuddyDTO rxBuddyDTO = TestDataProvider.getRxBuddyDTO();
        RxBuddyDTO.RegistryDTO registryDTO = new RxBuddyDTO.RegistryDTO();
        registryDTO.setProvenance(provenanceDTO);
        registryDTO.setNextVisitDate(new Date());
        rxBuddyDTO.setRegistry(registryDTO);
        rxBuddyDTO.setPatientId(TestConstants.STRING_ONE);
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setLastSyncTime(new Date());
        request.setCurrentSyncTime(new Date());
        List<RxBuddy> rxBuddies = List.of(rxBuddy);

        //when
        when(rxBuddyRepository.findByVillageIds(request.getVillageIds(),
                request.getLastSyncTime(), request.getCurrentSyncTime(), Boolean.TRUE)).thenReturn(rxBuddies);
        when(rxBuddyMapper.toDto(rxBuddy)).thenReturn(rxBuddyDTO);

        //then
        List<RxBuddyDTO> response = rxBuddyService.getRxBuddies(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateRxBuddyFollowUp() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        RxBuddyDTO rxBuddyDTO = TestDataProvider.getRxBuddyDTO();
        RxBuddyDTO.RegistryDTO registryDTO = new RxBuddyDTO.RegistryDTO();
        registryDTO.setProvenance(provenanceDTO);
        registryDTO.setNextVisitDate(new Date());
        rxBuddyDTO.setRegistry(registryDTO);
        rxBuddyDTO.setPatientId(TestConstants.STRING_ONE);
        RxBuddyDTO.FollowUpDTO followUp = new RxBuddyDTO.FollowUpDTO();
        followUp.setHadReactionToYourMedications(Boolean.TRUE);
        followUp.setProvenance(provenanceDTO);

        rxBuddyDTO.setFollowUps(List.of(followUp));

        RxBuddyFollowUp rxBuddyFollowUp = new RxBuddyFollowUp();
        rxBuddyFollowUp.setHadReactionToYourMedications(Boolean.TRUE);

        //when
        when(rxBuddyFollowUpRepository.saveAll(anyList())).thenReturn(List.of(rxBuddyFollowUp));

        //then
        RxBuddyDTO response = rxBuddyService.updateRxBuddyFollowUp(rxBuddyDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateRxBuddyFollowUp_persistsEveryFollowUpInOneSaveAll() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        RxBuddyDTO rxBuddyDTO = TestDataProvider.getRxBuddyDTO();
        rxBuddyDTO.setId(TestConstants.ONE);
        // null entry guards the Objects.nonNull check inside the loop; null next visit date keeps
        // createFollowUp out of the way so this test only covers the RxBuddyFollowUp persistence.
        rxBuddyDTO.setFollowUps(Arrays.asList(
                buildFollowUp(provenanceDTO, Boolean.TRUE, null),
                null,
                buildFollowUp(provenanceDTO, Boolean.FALSE, null)));

        //when
        when(rxBuddyFollowUpRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        //then
        RxBuddyDTO response = rxBuddyService.updateRxBuddyFollowUp(rxBuddyDTO);

        Assertions.assertNotNull(response);
        ArgumentCaptor<List<RxBuddyFollowUp>> captor = ArgumentCaptor.forClass(List.class);
        verify(rxBuddyFollowUpRepository).saveAll(captor.capture());
        verify(rxBuddyFollowUpRepository, never()).save(any());
        List<RxBuddyFollowUp> saved = captor.getValue();
        Assertions.assertEquals(2, saved.size());
        Assertions.assertTrue(saved.stream().allMatch(followUp ->
                TestConstants.ONE.equals(followUp.getRxBuddyId())
                        && provenanceDTO.getSpiceUserId().equals(followUp.getCreatedBy())
                        && provenanceDTO.getSpiceUserId().equals(followUp.getUpdatedBy())));
        Assertions.assertEquals(List.of(Boolean.TRUE, Boolean.FALSE),
                saved.stream().map(RxBuddyFollowUp::getHadReactionToYourMedications).toList());
        // no next visit date, so no follow-up is created off the back of these rows
        verify(followUpService, never()).createFollowUp(any(FollowUpDTO.class));
    }

    @Test
    void updateRxBuddyFollowUp_closesOpenCallRegistersInOneSaveAll() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        RxBuddyDTO rxBuddyDTO = TestDataProvider.getRxBuddyDTO();
        rxBuddyDTO.setId(TestConstants.ONE);
        rxBuddyDTO.setFollowUps(List.of(buildFollowUp(provenanceDTO, Boolean.TRUE, new Date())));
        CallRegister first = TestDataProvider.getCallRegister();
        CallRegister second = TestDataProvider.getCallRegister();
        second.setId(TestConstants.TWO);
        List<CallRegister> openCallRegisters = List.of(first, second);

        //when
        when(rxBuddyFollowUpRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                rxBuddyDTO.getPatientMemberId(),
                List.of(Constants.RX_BUDDY), List.of(AppointmentType.HH_VISIT), Boolean.FALSE)
        ).thenReturn(openCallRegisters);

        //then
        RxBuddyDTO response = rxBuddyService.updateRxBuddyFollowUp(rxBuddyDTO);

        Assertions.assertNotNull(response);
        ArgumentCaptor<List<CallRegister>> captor = ArgumentCaptor.forClass(List.class);
        verify(callRegisterRepository).saveAll(captor.capture());
        verify(callRegisterRepository, never()).save(any());
        Assertions.assertEquals(2, captor.getValue().size());
        Assertions.assertTrue(captor.getValue().stream().allMatch(callRegister ->
                Boolean.TRUE.equals(callRegister.getIsCompleted())
                        && InteractionMode.ASSESSMENT.equals(callRegister.getLastInteractionMode())
                        && provenanceDTO.getSpiceUserId().equals(callRegister.getUpdatedBy())));
        // the RxBuddyFollowUp rows are flushed before the follow-up is created
        InOrder inOrder = inOrder(rxBuddyFollowUpRepository, callRegisterRepository, followUpService);
        inOrder.verify(rxBuddyFollowUpRepository).saveAll(anyList());
        inOrder.verify(callRegisterRepository).saveAll(anyList());
        inOrder.verify(followUpService).createFollowUp(any(FollowUpDTO.class));
    }

    private RxBuddyDTO.FollowUpDTO buildFollowUp(ProvenanceDTO provenanceDTO, Boolean hadReaction, Date nextVisitDate) {
        RxBuddyDTO.FollowUpDTO followUp = new RxBuddyDTO.FollowUpDTO();
        followUp.setHadReactionToYourMedications(hadReaction);
        followUp.setProvenance(provenanceDTO);
        followUp.setNextVisitDate(nextVisitDate);
        return followUp;
    }
}
package com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.impl;

import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddy;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddyFollowUp;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.mapper.RxBuddyMapper;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository.RxBuddyFollowUpRepository;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository.RxBuddyRepository;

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
        when(callRegisterRepository.save(callRegister)).thenReturn(callRegister);
        when(followUpService.createFollowUp(followUpDTO)).thenReturn(followUpDTO);
        when(rxBuddyMapper.toDto(rxBuddy)).thenReturn(rxBuddyDTO);

        //then
        RxBuddyDTO response = rxBuddyService.createRxBuddy(rxBuddyDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response.getVillageId(), TestConstants.STRING_ONE);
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
                request.getLastSyncTime(), request.getCurrentSyncTime())).thenReturn(rxBuddies);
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
        followUp.setRxBuddyId(TestConstants.ONE);
        followUp.setHadReactionToYourMedications(Boolean.TRUE);
        followUp.setProvenance(provenanceDTO);

        RxBuddyFollowUp rxBuddyFollowUp = new RxBuddyFollowUp();
        rxBuddyFollowUp.setHadReactionToYourMedications(Boolean.TRUE);

        //when
        when(rxBuddyFollowUpRepository.save(rxBuddyFollowUp)).thenReturn(rxBuddyFollowUp);

        //then
        RxBuddyDTO response = rxBuddyService.updateRxBuddyFollowUp(rxBuddyDTO);
        Assertions.assertNotNull(response);
    }
}
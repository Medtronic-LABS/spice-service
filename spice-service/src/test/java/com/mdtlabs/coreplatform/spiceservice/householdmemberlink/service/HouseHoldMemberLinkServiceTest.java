package com.mdtlabs.coreplatform.spiceservice.householdmemberlink.service;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberLinkDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMemberLink;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.householdmemberlink.respository.HouseholdMemberLinkRepository;
import com.mdtlabs.coreplatform.spiceservice.householdmemberlink.service.impl.HouseholdMemberLinkServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HouseHoldMemberLinkServiceTest {

    @InjectMocks
    private HouseholdMemberLinkServiceImpl householdMemberLinkService;

    @Mock
    private HouseholdMemberLinkRepository householdMemberLinkRepository;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private CallRegisterDetailRepository callRegisterDetailRepository;

    @Test
    void createHouseholdMemberLink() {
        //given
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        HouseholdMemberLink householdMemberLink = new HouseholdMemberLink();
        householdMemberLink.setMemberId(householdMemberDTO.getId());
        householdMemberLink.setPatientId(householdMemberDTO.getPatientId());
        householdMemberLink.setVillageId(householdMemberDTO.getVillageId());
        householdMemberLink.setStatus(Constants.UNASSIGNED);
        householdMemberLink.setName(householdMemberDTO.getName());
        //when
        when(householdMemberLinkRepository.save(householdMemberLink)).thenReturn(householdMemberLink);
        //then
        householdMemberLinkService.createHouseholdMemberLink(householdMemberDTO);
        Mockito.verify(householdMemberLinkRepository).save(householdMemberLink);
    }

    @Test
    void getHouseholdMemberLinkList() {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        List<String> villageIds = requestDTO.getVillageIds();
        List<HouseholdMemberLink> householdMemberLinks = new ArrayList<>();
        when(householdMemberLinkRepository.findByVillageIds(villageIds, Constants.UNASSIGNED, requestDTO.getLastSyncTime(),
                requestDTO.getCurrentSyncTime())).thenReturn(householdMemberLinks);
        List<HouseholdMemberLinkDTO> response = householdMemberLinkService.getHouseholdMemberLinkList(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateHouseholdMemberLink() {
        HouseholdMemberLinkDTO householdMemberLinkDTO = new HouseholdMemberLinkDTO();
        householdMemberLinkDTO.setProvenance(TestDataProvider.getProvenance());
        householdMemberLinkDTO.getProvenance().setSpiceUserId(1L);
        CallRegister existingCallRegister = TestDataProvider.getCallRegister();
        CallRegisterDetailDTO callRegisterDetailDTO = new CallRegisterDetailDTO();
        householdMemberLinkDTO.setCallRegisterDetail(List.of(callRegisterDetailDTO));
        CallRegister callRegister = TestDataProvider.getCallRegister();
        callRegister.setId(1L);
        callRegister.setAttempts(TestDataProvider.getCallRegister().getAttempts());
        int existingAttempt = callRegister.getAttempts();
        callRegisterDetailDTO.setCallDate(new Date());
        callRegisterDetailDTO.setDuration(Double.valueOf(TestConstants.INT_ONE));
        callRegister.setAttempts(existingAttempt + householdMemberLinkDTO.getCallRegisterDetail().size());
        callRegister.setCreatedBy(householdMemberLinkDTO.getProvenance().getSpiceUserId());
        callRegister.setUpdatedBy(householdMemberLinkDTO.getProvenance().getSpiceUserId());
        callRegister.setType(AppointmentType.HH_MAPPING);
        CallRegisterDetail callRegisterDetail = TestDataProvider.getCallRegisterDetail();
        callRegisterDetail.setCallRegisterId(callRegister.getId());
        callRegisterDetail.setCallDate(callRegisterDetailDTO.getCallDate());
        callRegisterDetail.setAttempts(++existingAttempt);
        callRegisterDetail.setCreatedBy(householdMemberLinkDTO.getProvenance().getSpiceUserId());
        callRegisterDetail.setUpdatedBy(householdMemberLinkDTO.getProvenance().getSpiceUserId());
        callRegisterDetail.setDuration(callRegisterDetailDTO.getDuration());
        //when
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalse(householdMemberLinkDTO.getMemberId(), AppointmentType.HH_MAPPING)).thenReturn(existingCallRegister);
        when(callRegisterRepository.save(callRegister)).thenReturn(existingCallRegister);
        when(callRegisterDetailRepository.save(callRegisterDetail)).thenReturn(callRegisterDetail);
        //then
        householdMemberLinkService.updateHouseholdMemberLink(householdMemberLinkDTO);
        Mockito.verify(callRegisterRepository).save(callRegister);
    }

    @Test
    void updateMemberLink() {
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        List<HouseholdMemberDTO> householdMemberDto = List.of(householdMemberDTO);
        List<HouseholdMemberLink> householdMemberLinks = new ArrayList<>();
        List<String> memberIds = householdMemberDto.stream()
                .map(HouseholdMemberDTO::getId)
                .toList();
        HouseholdMemberLink houseMember = new HouseholdMemberLink();
        houseMember.setStatus(Constants.ASSIGNED);
        houseMember.setHouseholdId(TestDataProvider.getHouseHoldMember().getId());
        List<HouseholdMemberLink> householdMemberLinkResponse = new ArrayList<>();
        householdMemberLinkResponse.add(houseMember);
        //when
        when(householdMemberLinkRepository.findByMemberIdInAndIsDeletedFalseAndIsActiveTrue(memberIds)).thenReturn(householdMemberLinks);
        when(householdMemberLinkRepository.saveAll(householdMemberLinkResponse)).thenReturn(householdMemberLinks);

        //then
        householdMemberLinkService.updateMemberLink(householdMemberDto);
        Mockito.verify(householdMemberLinkRepository).findByMemberIdInAndIsDeletedFalseAndIsActiveTrue(memberIds);
    }

    /**
     * UHIS-2713 review (P1): a member can still have more than one active household_member_link
     * row left over from the historical duplicate-insert bug. updateMemberLink must assign ALL of
     * a member's active rows, not just the first match - otherwise the duplicate's twin is stuck
     * showing Unassigned forever and keeps reappearing in the SK app's unassigned-members list.
     */
    @Test
    void updateMemberLink_updatesEveryActiveLinkForTheSameMember_notJustTheFirst() {
        //given - the same member has two duplicate active link rows (the historical bug)
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.MEMBER_ID);
        householdMemberDTO.setHouseholdId(TestConstants.STRING_ONE);
        List<HouseholdMemberDTO> householdMemberDto = List.of(householdMemberDTO);
        List<String> memberIds = List.of(TestConstants.MEMBER_ID);

        HouseholdMemberLink first = new HouseholdMemberLink();
        first.setId(1L);
        first.setMemberId(TestConstants.MEMBER_ID);
        first.setStatus(Constants.UNASSIGNED);
        HouseholdMemberLink duplicate = new HouseholdMemberLink();
        duplicate.setId(2L);
        duplicate.setMemberId(TestConstants.MEMBER_ID);
        duplicate.setStatus(Constants.UNASSIGNED);

        //when
        when(householdMemberLinkRepository.findByMemberIdInAndIsDeletedFalseAndIsActiveTrue(memberIds))
                .thenReturn(List.of(first, duplicate));

        //then
        householdMemberLinkService.updateMemberLink(householdMemberDto);

        Assertions.assertEquals(Constants.ASSIGNED, first.getStatus());
        Assertions.assertEquals(Constants.ASSIGNED, duplicate.getStatus());
        Assertions.assertEquals(TestConstants.STRING_ONE, first.getHouseholdId());
        Assertions.assertEquals(TestConstants.STRING_ONE, duplicate.getHouseholdId());
        Mockito.verify(householdMemberLinkRepository).saveAll(List.of(first, duplicate));
    }
}

package com.mdtlabs.coreplatform.spiceservice.household.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentCaptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.household.service.impl.HouseholdServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.householdmemberlink.service.HouseholdMemberLinkService;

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
class HouseholdServiceTest {
    @InjectMocks
    HouseholdServiceImpl householdService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private HouseholdMemberLinkService householdMemberLinkService;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Test
    void createHousehold() {
        //given
        TestDataProvider.init();
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createHouseHold("BearerTest", "mob", householdDTO)).thenReturn(householdDTO);
        //then
        HouseholdDTO response = householdService.createHousehold(householdDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void updateHouseHold() {
        //given
        TestDataProvider.init();
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.updateHouseHold("BearerTest", "mob", householdDTO)).thenReturn(householdDTO);
        //then
        HouseholdDTO response = householdService.updateHousehold(householdDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseHold() {
        //given
        TestDataProvider.init();
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseHold("BearerTest", "mob", TestConstants.STRING_ONE)).thenReturn(householdDTO);
        //then
        HouseholdDTO response = householdService.getHousehold(TestConstants.STRING_ONE);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createHouseHoldMember() {
        //given
        TestDataProvider.init();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setSpiceUserId(TestConstants.TWO);
        provenance.setSpiceRole(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER);
        householdMemberDTO.setProvenance(provenance);
        //when
        TestDataProvider.getStaticMock();
        ArgumentCaptor<HouseholdMemberDTO> memberCaptor = ArgumentCaptor.forClass(HouseholdMemberDTO.class);
        when(fhirServiceApiInterface.createHouseHoldMember(eq("BearerTest"), eq("mob"), memberCaptor.capture()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        doNothing().when(householdMemberLinkService).createHouseholdMemberLink(householdMemberDTO);
        //then
        HouseholdMemberDTO response = householdService.createHouseholdMember(householdMemberDTO);
        Assertions.assertNotNull(response);
        HouseholdMemberDTO sentToFhir = memberCaptor.getValue();
        Assertions.assertEquals(TestConstants.TWO, sentToFhir.getCreatedBySpiceUserId());
        Assertions.assertEquals(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER,
                sentToFhir.getCreatedByRoleName());
        TestDataProvider.cleanUp();
    }

    @Test
    void updateHouseholdMember() {
        //given
        TestDataProvider.init();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.updateHouseHoldMember("BearerTest", "mob", householdMemberDTO)).thenReturn(householdMemberDTO);
        //then
        HouseholdMemberDTO response = householdService.updateHouseholdMember(householdMemberDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdList() {
        //given
        TestDataProvider.init();
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setSkip(TestConstants.INT_ZERO);
        requestDTO.setLimit(TestConstants.INT_ONE);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdList("BearerTest", "mob", requestDTO)).thenReturn(List.of(householdDTO)).thenReturn(new ArrayList<>());

        //then
        List<HouseholdDTO> response = householdService.getHouseholdList(requestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdMemberList() {
        //given
        TestDataProvider.init();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setSkip(TestConstants.INT_ZERO);
        requestDTO.setLimit(TestConstants.INT_ONE);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberList(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(List.of(householdMemberDTO)).thenReturn(new ArrayList<>());

        //then
        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberList(requestDTO);
        Assertions.assertNotNull(response);
        verify(followUpService, never()).getFollowUpList(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdMemberList_chcpRole_mergesMembersFromFollowUps() {
        TestDataProvider.init();
        HouseholdMemberDTO createdMember = TestDataProvider.getHouseHoldMember();
        createdMember.setId("created-1");
        HouseholdMemberDTO followUpMember = TestDataProvider.getHouseHoldMember();
        followUpMember.setId("follow-up-2");

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(99L);
        requestDTO.setSkip(TestConstants.INT_ZERO);
        requestDTO.setLimit(TestConstants.INT_ONE);

        FollowUpDTO followUp = new FollowUpDTO();
        followUp.setMemberId("follow-up-2");

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberList(anyString(), anyString(), any()))
                .thenReturn(List.of(createdMember))
                .thenReturn(Collections.emptyList());
        when(followUpService.getFollowUpList(requestDTO)).thenReturn(List.of(followUp));
        when(fhirServiceApiInterface.getHouseholdMemberByIds(anyString(), anyString(), eq(List.of("follow-up-2"))))
                .thenReturn(List.of(followUpMember));

        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberList(requestDTO);

        Assertions.assertEquals(2, response.size());
        Assertions.assertTrue(response.stream().anyMatch(member -> "created-1".equals(member.getId())));
        Assertions.assertTrue(response.stream().anyMatch(member -> "follow-up-2".equals(member.getId())));
        verify(followUpService).getFollowUpList(requestDTO);
        verify(fhirServiceApiInterface).getHouseholdMemberByIds(anyString(), anyString(), eq(List.of("follow-up-2")));
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdMemberList_chcpRole_skipsMemberFetchWhenAlreadyPresent() {
        TestDataProvider.init();
        HouseholdMemberDTO createdMember = TestDataProvider.getHouseHoldMember();
        createdMember.setId("shared-1");

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(99L);
        requestDTO.setSkip(TestConstants.INT_ZERO);
        requestDTO.setLimit(TestConstants.INT_ONE);

        FollowUpDTO followUp = new FollowUpDTO();
        followUp.setMemberId("shared-1");

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberList(anyString(), anyString(), any()))
                .thenReturn(List.of(createdMember))
                .thenReturn(Collections.emptyList());
        when(followUpService.getFollowUpList(requestDTO)).thenReturn(List.of(followUp));

        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberList(requestDTO);

        Assertions.assertEquals(1, response.size());
        verify(fhirServiceApiInterface, never()).getHouseholdMemberByIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdList_withNullResponse() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdList(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(null);

        //then
        List<HouseholdDTO> response = householdService.getHouseholdList(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getHouseholdListV2() {
        //given
        TestDataProvider.init();
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        RequestDTO requestDTO = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdListV2("BearerTest", "mob", requestDTO)).thenReturn(List.of(householdDTO));

        //then
        List<HouseholdDTO> response = householdService.getHouseholdListV2(requestDTO);
        Assertions.assertEquals(List.of(householdDTO), response);
        verify(fhirServiceApiInterface, never()).getHouseholdList(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdListV2_withNullResponse() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdListV2(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(null);

        //then
        List<HouseholdDTO> response = householdService.getHouseholdListV2(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getHouseholdMemberListV2() {
        //given
        TestDataProvider.init();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        RequestDTO requestDTO = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberListV2(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(List.of(householdMemberDTO));

        //then
        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberListV2(requestDTO);
        Assertions.assertEquals(List.of(householdMemberDTO), response);
        verify(followUpService, never()).getFollowUpList(any());
        verify(fhirServiceApiInterface, never()).getHouseholdMemberList(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdMemberListV2_chcpRole_mergesMembersFromFollowUps() {
        TestDataProvider.init();
        HouseholdMemberDTO createdMember = TestDataProvider.getHouseHoldMember();
        createdMember.setId("created-1");
        HouseholdMemberDTO followUpMember = TestDataProvider.getHouseHoldMember();
        followUpMember.setId("follow-up-2");

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setRoleName(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP);
        requestDTO.setUserId(99L);

        FollowUpDTO followUp = new FollowUpDTO();
        followUp.setMemberId("follow-up-2");

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberListV2(anyString(), anyString(), any()))
                .thenReturn(List.of(createdMember));
        when(followUpService.getFollowUpList(requestDTO)).thenReturn(List.of(followUp));
        when(fhirServiceApiInterface.getHouseholdMemberByIds(anyString(), anyString(), eq(List.of("follow-up-2"))))
                .thenReturn(List.of(followUpMember));

        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberListV2(requestDTO);

        Assertions.assertEquals(2, response.size());
        Assertions.assertTrue(response.stream().anyMatch(member -> "created-1".equals(member.getId())));
        Assertions.assertTrue(response.stream().anyMatch(member -> "follow-up-2".equals(member.getId())));
        verify(followUpService).getFollowUpList(requestDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void getHouseholdMemberListV2_withNullResponse() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberListV2(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(null);

        //then
        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberListV2(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getHouseholdMemberList_withNullResponse() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberList(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(null);

        //then
        List<HouseholdMemberDTO> response = householdService.getHouseholdMemberList(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
    }
}

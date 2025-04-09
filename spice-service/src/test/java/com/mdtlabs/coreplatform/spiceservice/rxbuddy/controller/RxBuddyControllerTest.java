package com.mdtlabs.coreplatform.spiceservice.rxbuddy.controller;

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

import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RxBuddyControllerTest {

    @InjectMocks
    private RxBuddyController rxBuddyController;

    @Mock
    private RxBuddyService rxBuddyService;

    @Test
    void createRxBuddy() {
        //given
        RxBuddyDTO rxBuddyDTO = new RxBuddyDTO();
        rxBuddyDTO.setId(TestConstants.ONE);

        //when
        when(rxBuddyService.createRxBuddy(rxBuddyDTO)).thenReturn(rxBuddyDTO);

        //then
        RxBuddyDTO result = rxBuddyController.createRxBuddy(rxBuddyDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void getRxBuddies() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.MEMBER_ID);
        RxBuddyDTO rxBuddyDTO = new RxBuddyDTO();
        rxBuddyDTO.setId(TestConstants.ONE);

        //when
        when(rxBuddyService.getRxBuddies(requestDTO)).thenReturn(List.of(rxBuddyDTO));

        //then
        List<RxBuddyDTO> result = rxBuddyController.getRxBuddies(requestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void updateRxBuddyFollowUp() {
        //given
        RxBuddyDTO rxBuddyDTO = new RxBuddyDTO();
        rxBuddyDTO.setId(TestConstants.ONE);

        //when
        when(rxBuddyService.updateRxBuddyFollowUp(rxBuddyDTO)).thenReturn(rxBuddyDTO);

        //then
        RxBuddyDTO result = rxBuddyController.updateRxBuddyFollowUp(rxBuddyDTO);
        Assertions.assertNotNull(result);
    }
}
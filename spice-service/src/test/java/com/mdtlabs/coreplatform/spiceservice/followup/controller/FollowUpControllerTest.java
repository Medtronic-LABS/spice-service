package com.mdtlabs.coreplatform.spiceservice.followup.controller;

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

import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;

/**
 * <p>
 * FollowUpControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in FollowUpController class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FollowUpControllerTest {

    @InjectMocks
    FollowUpController followUpController;

    @Mock
    FollowUpService followUpService;

    @Test
    void createFollowUp() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();

        //when
        when(followUpService.createFollowUp(followUpDTO)).thenReturn(followUpDTO);

        //then
        FollowUpDTO response = followUpController.createFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateFollowUp() {
        //given
        FollowUpDTO followUpDTO = TestDataProvider.getFollowUp();

        //when
        when(followUpService.updateFollowUp(followUpDTO)).thenReturn(followUpDTO);

        //then
        FollowUpDTO response = followUpController.updateFollowUp(followUpDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getFollowUpList() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        List<FollowUpDTO> followUpDTO = List.of(TestDataProvider.getFollowUp());

        //when
        when(followUpService.getFollowUpList(requestDTO)).thenReturn(followUpDTO);

        //then
        List<FollowUpDTO> response = followUpController.getFollowUpList(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getFollowUpCriteria() {
        //given
        FollowUpCriteria followUpCriteria = TestDataProvider.getFollowUpCriteria();
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        //when
        when(followUpService.getFollowUpCriteria(requestDTO)).thenReturn(followUpCriteria);

        //then
        FollowUpCriteria response = followUpController.getFollowUpCriteria(requestDTO);
        Assertions.assertNotNull(response);
    }

}

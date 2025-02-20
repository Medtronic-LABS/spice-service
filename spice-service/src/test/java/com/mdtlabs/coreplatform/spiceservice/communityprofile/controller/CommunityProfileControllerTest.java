package com.mdtlabs.coreplatform.spiceservice.communityprofile.controller;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CommunityProfile;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.service.CommunityProfileService;

/**
 * <p>
 * CommunityProfileControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in CommunityProfileController class.
 * </p>
 *
 * @author John Kennedy A created on Feb 20 2025
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommunityProfileControllerTest {

    @InjectMocks
    private CommunityProfileController communityProfileController;

    @Mock
    private CommunityProfileService communityProfileService;

    @Mock
    private ModelMapper modelMapper;

    @Test
    void createCommunityProfile() {
        //given
        CommunityProfile communityProfile = TestDataProvider.getCommunityProfile();
        CommunityProfileDTO communityProfileDTO = TestDataProvider.getCommunityProfileDTO();

        //when
        when(modelMapper.map(communityProfileDTO, CommunityProfile.class)).thenReturn(communityProfile);
        when(communityProfileService.createCommunityProfile(communityProfile)).thenReturn(communityProfileDTO);

        //then
        CommunityProfileDTO response = communityProfileController.createCommunityProfile(communityProfileDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getCommunityProfiles() {
        //given
        RequestDTO request  = TestDataProvider.getRequestDTO();
        List<CommunityProfileDTO> communityProfileDTOS = List.of(TestDataProvider.getCommunityProfileDTO());

        //when
        when(communityProfileService.getCommunityProfiles(request)).thenReturn(communityProfileDTOS);

        //then
        List<CommunityProfileDTO> response = communityProfileController.getCommunityProfiles(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateCommunityProfile() {
        //given
        CommunityProfile communityProfile = TestDataProvider.getCommunityProfile();
        CommunityProfileDTO communityProfileDTO = TestDataProvider.getCommunityProfileDTO();

        //when
        when(modelMapper.map(communityProfileDTO, CommunityProfile.class)).thenReturn(communityProfile);
        when(communityProfileService.updateCommunityProfile(communityProfile)).thenReturn(communityProfileDTO);

        //then
        CommunityProfileDTO response = communityProfileController.updateCommunityProfile(communityProfileDTO);
        Assertions.assertNotNull(response);
    }
}
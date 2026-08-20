package com.mdtlabs.coreplatform.spiceservice.communityprofile.service;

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
import org.modelmapper.internal.InheritingConfiguration;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CommunityProfile;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.repository.CommunityProfileRepository;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.service.impl.CommunityProfileServiceImpl;

/**
 * <p>
 * CommunityProfileServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in CommunityProfileService class.
 * </p>
 *
 * @author John Kennedy A created on Feb 20 2025
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommunityProfileServiceImplTest {

    @InjectMocks
    private CommunityProfileServiceImpl communityProfileService;

    @Mock
    private CommunityProfileRepository communityProfileRepository;

    @Mock
    private ModelMapper modelMapper;

    @Test
    void getCommunityProfiles() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        CommunityProfile communityProfile = TestDataProvider.getCommunityProfile();
        List<CommunityProfile> communityProfiles = List.of(TestDataProvider.getCommunityProfile());
        CommunityProfileDTO communityProfileDTO = TestDataProvider.getCommunityProfileDTO();

        //when
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(communityProfileRepository.findByVillageIds(requestDTO.getVillageIds(),
                        requestDTO.getLastSyncTime(), requestDTO.getCurrentSyncTime())).thenReturn(communityProfiles);
        when(modelMapper.map(communityProfile, CommunityProfileDTO.class)).thenReturn(communityProfileDTO);

        //then
        List<CommunityProfileDTO> response = communityProfileService.getCommunityProfiles(requestDTO);
        Assertions.assertNotNull(response);
    }

}

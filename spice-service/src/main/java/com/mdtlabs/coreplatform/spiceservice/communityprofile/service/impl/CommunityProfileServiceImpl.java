package com.mdtlabs.coreplatform.spiceservice.communityprofile.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CommunityProfile;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.repository.CommunityProfileRepository;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.service.CommunityProfileService;

/**
 * <p>
 * This class is a service class to perform operation on community profile
 * operations.
 * </p>
 *
 * @author John Kennedy A Created on Feb 19, 2025.
 */
@Service
public class CommunityProfileServiceImpl implements CommunityProfileService {

    private final ModelMapper modelMapper;
    private final CommunityProfileRepository communityProfileRepository;

    public CommunityProfileServiceImpl(ModelMapper modelMapper, CommunityProfileRepository communityProfileRepository) {
        this.modelMapper = modelMapper;
        this.communityProfileRepository = communityProfileRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<CommunityProfileDTO> getCommunityProfiles(RequestDTO request) {
        List<CommunityProfileDTO> communityProfileDTOS = new ArrayList<>();
        if (request.getVillageIds() == null || request.getVillageIds().isEmpty()) {
            return communityProfileDTOS;
        }
        List<CommunityProfile> communityProfiles = communityProfileRepository.findByVillageIds(request.getVillageIds(),
                request.getLastSyncTime(), request.getCurrentSyncTime());
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        communityProfiles.forEach(communityProfile -> {
            CommunityProfileDTO communityProfileDTO = modelMapper.map(communityProfile, CommunityProfileDTO.class);
            communityProfileDTOS.add(communityProfileDTO);
        });
        return communityProfileDTOS;
    }
}

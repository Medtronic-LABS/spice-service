package com.mdtlabs.coreplatform.spiceservice.communityprofile.controller;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CommunityProfile;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.service.CommunityProfileService;

/**
 * Controller for handling community profile operations.
 * <p>
 * This controller provides endpoints for creating, updating, and retrieving community profile records.
 * It interacts with the {@link CommunityProfileService} to perform these operations.
 * </p>
 *
 * @author John Kennedy A
 * Created on Feb 19, 2025.
 */
@RestController
@RequestMapping("/community-profile")
public class CommunityProfileController {

    private final CommunityProfileService communityProfileService;
    private final ModelMapper modelMapper;

    public CommunityProfileController(CommunityProfileService communityProfileService, ModelMapper modelMapper) {
        this.communityProfileService = communityProfileService;
        this.modelMapper = modelMapper;
    }

    /**
     * Creates a community profile record.
     * <p>
     * This endpoint accepts a {@link CommunityProfileDTO} object as input,
     * and calls the community profile service to create a new community profile record.
     * </p>
     *
     * @param communityProfileDTO The community profile details as a {@link CommunityProfileDTO} object.
     * @return The created {@link CommunityProfileDTO} object.
     */
    @PostMapping("/create")
    public CommunityProfileDTO createCommunityProfile(@RequestBody CommunityProfileDTO communityProfileDTO) {
        CommunityProfile communityProfile = modelMapper.map(communityProfileDTO, CommunityProfile.class);
        if (communityProfileDTO.getProvenance() != null) {
            communityProfile.setCreatedBy(communityProfileDTO.getProvenance().getSpiceUserId());
            communityProfile.setUpdatedBy(communityProfileDTO.getProvenance().getSpiceUserId());
        }
        return communityProfileService.createCommunityProfile(communityProfile);
    }


    /**
     * Retrieves a list of community profile records based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link RequestDTO} object containing the criteria for retrieving community profile records,
     * and returns a list of {@link CommunityProfileDTO} objects that match the criteria.
     * </p>
     *
     * @param request The criteria for retrieving community profile records as a {@link RequestDTO} object.
     * @return A list of {@link CommunityProfileDTO} objects.
     */
    @PostMapping("/list")
    public List<CommunityProfileDTO> getCommunityProfiles(@RequestBody RequestDTO request) {
        return communityProfileService.getCommunityProfiles(request);
    }

    /**
     * Updates an existing community profile record.
     * <p>
     * This endpoint accepts a {@link CommunityProfileDTO} object as input,
     * and calls the community profile service to update the community profile record.
     * </p>
     *
     * @param communityProfileDTO The community profile details to be updated as a {@link CommunityProfileDTO} object.
     * @return The updated {@link CommunityProfileDTO} object.
     */
    @PostMapping("/update")
    public CommunityProfileDTO updateCommunityProfile(@RequestBody CommunityProfileDTO communityProfileDTO) {
        CommunityProfile communityProfile = modelMapper.map(communityProfileDTO, CommunityProfile.class);
        if (communityProfileDTO.getProvenance() != null) {
            communityProfile.setUpdatedBy(communityProfileDTO.getProvenance().getSpiceUserId());
        }
        return communityProfileService.updateCommunityProfile(communityProfile);
    }
}

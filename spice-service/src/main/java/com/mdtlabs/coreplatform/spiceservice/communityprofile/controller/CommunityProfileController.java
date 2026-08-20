package com.mdtlabs.coreplatform.spiceservice.communityprofile.controller;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.communityprofile.service.CommunityProfileService;

/**
 * Controller for handling community profile operations.
 * <p>
 * This controller provides the endpoint for retrieving community profile records.
 * It interacts with the {@link CommunityProfileService} to perform this operation.
 * </p>
 *
 * @author John Kennedy A
 * Created on Feb 19, 2025.
 */
@RestController
@RequestMapping("/community-profile")
public class CommunityProfileController {

    private final CommunityProfileService communityProfileService;

    public CommunityProfileController(CommunityProfileService communityProfileService) {
        this.communityProfileService = communityProfileService;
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
}

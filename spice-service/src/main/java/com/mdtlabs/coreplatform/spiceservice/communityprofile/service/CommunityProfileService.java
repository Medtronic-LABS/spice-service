package com.mdtlabs.coreplatform.spiceservice.communityprofile.service;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * Interface for community profile service operations.
 * <p>
 * Defines the contract for services handling community profile operations. It includes
 * retrieving a list of community profiles based on criteria.
 * </p>
 *
 * @author John Kennedy A
 * Created on Feb 19, 2025.
 */
public interface CommunityProfileService {

    /**
     * Retrieves a list of community profile records based on the provided criteria.
     * <p>
     * This method fetches a list of community profile records that match the criteria specified in the {@link RequestDTO} object.
     * It returns a list of {@link CommunityProfileDTO} objects that match the criteria.
     * </p>
     *
     * @param request The criteria for retrieving community profile records as a {@link RequestDTO} object.
     * @return A list of {@link CommunityProfileDTO} objects.
     */
    List<CommunityProfileDTO> getCommunityProfiles(RequestDTO request);
}

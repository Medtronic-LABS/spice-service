package com.mdtlabs.coreplatform.spiceservice.communityprofile.service;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CommunityProfileDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CommunityProfile;

/**
 * Interface for community profile service operations.
 * <p>
 * Defines the contract for services handling community profile operations. It includes creating and updating community profile records,
 * retrieving a list of community profiles based on criteria, and fetching community profile criteria based on a request.
 * </p>
 *
 * @author John Kennedy A
 * Created on Feb 19, 2025.
 */
public interface CommunityProfileService {
    
    /**
     * Creates a community profile record.
     * <p>
     * This method is responsible for creating a new community profile record based on the provided {@link CommunityProfile} details.
     * It returns the created community profile record.
     * </p>
     *
     * @param communityProfile The community profile details as a {@link CommunityProfile} object.
     * @return The created {@link CommunityProfileDTO} object.
     */
    CommunityProfileDTO createCommunityProfile(CommunityProfile communityProfile);
    
    /**
     * Updates an existing community profile record.
     * <p>
     * This method updates an existing community profile record with the details provided in the {@link CommunityProfile} object.
     * It returns the updated community profile record.
     * </p>
     *
     * @param communityProfileDTO The community profile details to be updated as a {@link CommunityProfile} object.
     * @return The updated {@link CommunityProfile} object.
     */
    CommunityProfileDTO updateCommunityProfile(CommunityProfile communityProfileDTO);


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

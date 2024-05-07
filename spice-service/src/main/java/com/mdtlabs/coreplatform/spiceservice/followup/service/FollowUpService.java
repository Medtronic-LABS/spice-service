package com.mdtlabs.coreplatform.spiceservice.followup.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

/**
 * <p>
 * This class is a service class to perform operation on follow up
 * operations.
 * </p>
 *
 * @author Maria Antony Created on April 29, 2024.
 */
public interface FollowUpService {

    /**
     * Create followup for household members
     *
     * @param followUp - FollowUpDTO Entity
     * @return FollowUpDTO
     */
    @PostMapping("/create")
    FollowUpDTO createFollowUp(FollowUpDTO followUp);

    /**
     * Update followup  for household members
     *
     * @param followUp - FollowUpDTO Entity
     * @return FollowUpDTO
     */
    @PostMapping("/update")
    FollowUpDTO updateFollowUp(FollowUpDTO followUp);

    /**
     * Retrieve follow-up list.
     *
     * @param request - RequestDTO Entity
     * @return FollowUpDTO List
     */
    List<FollowUpDTO> getFollowUpList(RequestDTO request);

    /**
     * Get followup criteria.
     *
     * @param request - RequestDTO Entity
     * @return FollowUpCriteria
     */
    FollowUpCriteria getFollowUpCriteria(RequestDTO request);

}

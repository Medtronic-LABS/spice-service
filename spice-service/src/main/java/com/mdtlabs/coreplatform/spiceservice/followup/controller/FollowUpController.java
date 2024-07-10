package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * This class is a controller class to perform operation on follow up
 * operations.
 * </p>
 *
 * @author Maria Antony Created on April 29, 2024.
 */
@RestController
@RequestMapping(value = "/follow-up")
@Validated
public class FollowUpController {

    @Autowired
    private FollowUpService followUpService;

    /**
     * Create followup for household members
     *
     * @param followUp - FollowUpDTO Entity
     * @return FollowUpDTO
     */
    @PostMapping("/create")
    public FollowUpDTO createFollowUp(@RequestBody FollowUpDTO followUp) {
        followUp.setFirstInteractionMode(InteractionMode.FOLLOW_UP);
        return followUpService.createFollowUp(followUp);
    }

    /**
     * Update followup for household members
     *
     * @param followUp - FollowUpDTO Entity
     * @return FollowUpDTO
     */
    @PostMapping("/update")
    public FollowUpDTO updateFollowUp(@RequestBody FollowUpDTO followUp) {
        followUp.setLastInteractionMode(InteractionMode.FOLLOW_UP);
        return followUpService.updateFollowUp(followUp);
    }

    /**
     * Retrieve followup list.
     *
     * @param request - RequestDTO Entity
     * @return FollowUpDTO List
     */
    @PostMapping("/list")
    public List<FollowUpDTO> getFollowUpList(@RequestBody RequestDTO request) {
        return followUpService.getFollowUpList(request);
    }

    /**
     * Get followup criteria.
     *
     * @param request - RequestDTO Entity
     * @return FollowUpCriteria
     */
    @PostMapping("/criteria")
    public FollowUpCriteria getFollowUpCriteria(@RequestBody RequestDTO request) {
        return followUpService.getFollowUpCriteria(request);
    }
}

package com.mdtlabs.coreplatform.spiceservice.rxbuddy.controller;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;

/**
 * Controller for handling rx buddy operations.
 * <p>
 * This controller provides endpoints for creating, updating, and retrieving rx buddy records.
 * It interacts with the {@link RxBuddyService} to perform these operations.
 * </p>
 *
 * @author John Kennedy A
 * Created on Apr 04, 2025.
 */
@RestController
@RequestMapping(value = "/rx-buddy")
public class RxBuddyController {

    private final RxBuddyService rxBuddyService;

    public RxBuddyController(RxBuddyService rxBuddyService) {
        this.rxBuddyService = rxBuddyService;
    }

    /**
     * Creates a rx buddy record.
     * <p>
     * This endpoint accepts a {@link RxBuddyDTO} object as input,
     * and calls the rx buddy service to create a new rx buddy record.
     * </p>
     *
     * @param rxBuddyDTO The rx buddy details as a {@link RxBuddyDTO} object.
     * @return The created {@link RxBuddyDTO} object.
     */
    @PostMapping("/create")
    public RxBuddyDTO createRxBuddy(@RequestBody RxBuddyDTO rxBuddyDTO) {
        return rxBuddyService.createRxBuddy(rxBuddyDTO);
    }
    
    /**
     * Retrieves a list of rx buddy records based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link RequestDTO} object containing the criteria for retrieving rx buddy records,
     * and returns a list of {@link RxBuddyDTO} objects that match the criteria.
     * </p>
     *
     * @param request The criteria for retrieving rx buddy records as a {@link RequestDTO} object.
     * @return A list of {@link RxBuddyDTO} objects.
     */
    @PostMapping("/list")
    public List<RxBuddyDTO> getRxBuddies(@RequestBody RequestDTO request) {
        return rxBuddyService.getRxBuddies(request);
    }

    /**
     * Updates an existing rx buddy record.
     * <p>
     * This endpoint accepts a {@link RxBuddyDTO} object as input,
     * and calls the rx buddy service to update the rx buddy record.
     * </p>
     *
     * @param rxBuddy The rx buddy details to be updated as a {@link RxBuddyDTO} object.
     * @return The updated {@link RxBuddyDTO} object.
     */
    @PostMapping("/update-followup")
    public RxBuddyDTO updateRxBuddyFollowUp(@RequestBody RxBuddyDTO rxBuddy) {
        return rxBuddyService.updateRxBuddyFollowUp(rxBuddy);
    }
}

package com.mdtlabs.coreplatform.spiceservice.rxbuddy.service;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;

/**
 * Interface for rx buddy service operations.
 * <p>
 * Defines the contract for services handling rx buddy operations. It includes creating and updating rx buddy records,
 * retrieving a list of rx buddy based on criteria, and fetching rx buddy criteria based on a request.
 * </p>
 *
 * @author John Kennedy A
 * Created on Apr 04, 2025.
 */
public interface RxBuddyService {

    /**
     * Creates a rx buddy record.
     * <p>
     * This method is responsible for creating a new rx buddy record based on the provided {@link RxBuddyDTO} details.
     * It returns the created rx buddy record.
     * </p>
     *
     * @param rxBuddy The rx buddy details as a {@link RxBuddyDTO} object.
     * @return The created {@link RxBuddyDTO} object.
     */
    RxBuddyDTO createRxBuddy(RxBuddyDTO rxBuddy);

    /**
     * Retrieves a list of rx buddy records based on the provided criteria.
     * <p>
     * This method fetches a list of rx buddy records that match the criteria specified in the {@link RequestDTO} object.
     * It returns a list of {@link RxBuddyDTO} objects that match the criteria.
     * </p>
     *
     * @param request The criteria for retrieving rx buddy records as a {@link RequestDTO} object.
     * @return A list of {@link RxBuddyDTO} objects.
     */
    List<RxBuddyDTO> getRxBuddies(RequestDTO request);

    /**
     * Updates an existing rx buddy record.
     * <p>
     * This method updates the rx buddy follow up record based on the provided {@link RxBuddyDTO} details.
     * Its returns the updated rx buddy record.
     * </p>
     *
     * @param rxBuddy The rx buddy details to be updated as a {@link RxBuddyDTO} object.
     * @return The updated {@link RxBuddyDTO} object.
     */
    RxBuddyDTO updateRxBuddyFollowUp(RxBuddyDTO rxBuddy);

    /**
     * close an existing rx buddy record.
     * <p>
     * This method close the rx buddy follow up record based on the memberid.
     * </p>
     *
     * @param memberId
     */
    void closeRxBuddy(String memberId);
}

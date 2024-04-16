package com.mdtlabs.coreplatform.spiceservice.household.service;


import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberSequenceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdSequenceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

import java.util.List;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 */
public interface HouseholdService {

    /**
     * The function creates a household using a list of household DTOs and returns a ResponseEntity with a
     * string.
     *
     * @param householdDTO A list of HouseholdDTO objects.
     * @return The method is returning a ResponseEntity object with a generic type of String.
     */
    HouseholdDTO createHousehold(HouseholdDTO householdDTO);

    /**
     * The function updates a household using a list of household DTOs and returns a ResponseEntity with a
     * string.
     *
     * @param householdDTO A list of HouseholdDTO objects.
     * @return The method is returning a ResponseEntity object with a generic type of String.
     */
    HouseholdDTO updateHousehold(HouseholdDTO householdDTO);

    /**
     * To get household details
     *
     * @param householdId A HouseholdDTO objects.
     * @return The method is returning a HouseholdDTO object.
     */
    HouseholdDTO getHousehold(String householdDTO);

    /**
     * To create household member
     *
     * @param HouseholdMemberDTO A HouseholdDTO Member.
     * @return The method is returning a HouseholdMemberDTO object.
     */
    HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO);

    /**
     * To create household member
     *
     * @param HouseholdMemberDTO A HouseholdDTO Member.
     * @return The method is returning a HouseholdMemberDTO object.
     */
    HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO);

    /**
     * Retrieve household list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdDTO List
     */
    List<HouseholdDTO> getHouseholdList(RequestDTO request);

    /**
     * Retrieve household member list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberDTO List
     */
    List<HouseholdMemberDTO> getHouseholdMemberList(RequestDTO request);

    /**
     * Get Household sequence by villages
     *
     * @param request - RequestDTO Entity
     * @return HouseholdSequenceDTO
     */
    List<HouseholdSequenceDTO> getHouseholdSequenceByVillages(RequestDTO request);

    /**
     * Get Household member sequence by villages
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberSequenceDTO List
     */
    List<HouseholdMemberSequenceDTO> getHouseholdMemberSequenceByVillages(RequestDTO request);

}

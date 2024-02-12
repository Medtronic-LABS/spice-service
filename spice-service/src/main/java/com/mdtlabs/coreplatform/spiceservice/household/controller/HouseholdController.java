package com.mdtlabs.coreplatform.spiceservice.household.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.household.service.HouseholdService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * <p>
 * This class is a controller class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 */
@RestController
@RequestMapping(value = "/household")
@Validated
public class HouseholdController {

    @Autowired
    private HouseholdService householdService;

    /**
     * Creates new household.
     *
     * @param householdDto - householdDto dto
     * @return householdDto Entity
     */
    @PostMapping("/create")
    public SuccessResponse<HouseholdDTO> createHousehold(@RequestBody HouseholdDTO householdDTO) {
        return new SuccessResponse<>(SuccessCode.HOUSEHOLD_SAVE, householdService.createHousehold(householdDTO), HttpStatus.OK);
    }

    /**
     * Get a household form FHIR DB.
     *
     * @param householdDto - householdDto dto
     * @return householdDto Entity
     */
    @GetMapping("/{householdId}")
    public SuccessResponse<HouseholdDTO> getHouseHold(@PathVariable(value = "householdId") String householdId) {
        return new SuccessResponse<>(SuccessCode.GOT_HOUSEHOLD, householdService.getHousehold(householdId), HttpStatus.OK);
    }

    /**
     * Creates new household Member.
     *
     * @param HouseholdMemberDTO - HouseholdMember Entity
     * @return HouseholdMember Entity
     */
    @PostMapping("/create-member")
    public SuccessResponse<HouseholdMemberDTO> createHouseholdMember(@RequestBody HouseholdMemberDTO householdMember) {
        return new SuccessResponse<>(SuccessCode.HOUSEHOLD_MEMBER_SAVE, householdService.createHouseholdMember(householdMember), HttpStatus.OK);
    }

    /**
     * Update Household Details
     *
     * @param HouseHoldDTO - Household Entity
     * @return HouseholdDTO Entity
     */
    @PostMapping("/update")
    public SuccessResponse<HouseholdDTO> updateHousehold(@RequestBody HouseholdDTO householdDTO) {
        return new SuccessResponse<>(SuccessCode.HOUSEHOLD_UPDATE, householdService.updateHousehold(householdDTO), HttpStatus.OK);
    }

    /**
     * Update household Member.
     *
     * @param HouseholdMemberDTO - HouseholdMember Entity
     * @return HouseholdMember Entity
     */
    @PostMapping("/update-member")
    public SuccessResponse<HouseholdMemberDTO> updateHouseholdMember(@RequestBody HouseholdMemberDTO householdMember) {
        return new SuccessResponse<>(SuccessCode.HOUSEHOLD_MEMBER_UPDATE, householdService.updateHouseholdMember(householdMember), HttpStatus.OK);
    }
}

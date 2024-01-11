package com.mdtlabs.coreplatform.spiceservice.household.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Household;
import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMember;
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
 * 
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
	public SuccessResponse<Household> createHousehold(@Validated @RequestBody
    HouseholdDTO householdDTO) {
		return new SuccessResponse<>(SuccessCode.HOUSEHOLD_SAVE,
        householdService.createHousehold(householdDTO), HttpStatus.CREATED);
	}

	/**
	 * Creates new household Member.
	 *
	 * @param HouseholdMember - HouseholdMember Entity
	 * @return HouseholdMember Entity
	 */
	@PostMapping("/create-member")
	public SuccessResponse<HouseholdMember> createHouseholdMember(@Validated @RequestBody
    HouseholdMember householdMember) {
		return new SuccessResponse<>(SuccessCode.HOUSEHOLD_SAVE,
        householdService.createHouseholdMember(householdMember), HttpStatus.CREATED);
	}
    
}

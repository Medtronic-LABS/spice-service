package com.mdtlabs.coreplatform.spiceservice.household.service;


import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Household;
import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMember;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 * 
 */
public interface HouseholdService {

    /**
	 * Creates a new Household based on householdDTO.
	 *
	 * @param householdDTO Object with household details.
	 * @return householdDTO - entity
	 */
    public Household createHousehold(HouseholdDTO householdDTO);

	/**
	 * Creates a new householdMember based on householdMember.
	 *
	 * @param householdMember Object with householdMember details.
	 * @return householdMember - entity
	 */
    public HouseholdMember createHouseholdMember(HouseholdMember householdMember);
    
}

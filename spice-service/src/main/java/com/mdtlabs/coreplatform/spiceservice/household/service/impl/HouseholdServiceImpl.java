package com.mdtlabs.coreplatform.spiceservice.household.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.household.service.HouseholdService;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 */
@Service
public class HouseholdServiceImpl implements HouseholdService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Override
    public HouseholdDTO createHousehold(HouseholdDTO householdDTO) {
        return fhirServiceApiInterface.createHouseHold(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdDTO);
    }

    @Override
    public HouseholdDTO updateHousehold(HouseholdDTO householdDTO) {
        return fhirServiceApiInterface.updateHouseHold(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdDTO);
    }

    @Override
    public HouseholdDTO getHousehold(String householdId) {
        return fhirServiceApiInterface.getHouseHold(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdId);
    }

    @Override
    public HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        return fhirServiceApiInterface.createHouseHoldMember(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);
    }

    @Override
    public HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        return fhirServiceApiInterface.updateHouseHoldMember(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);
    }

}

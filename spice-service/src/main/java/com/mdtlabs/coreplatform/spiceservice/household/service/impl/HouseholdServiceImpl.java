package com.mdtlabs.coreplatform.spiceservice.household.service.impl;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Household;
import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMember;
import com.mdtlabs.coreplatform.spiceservice.household.repository.HouseholdMemberRepository;
import com.mdtlabs.coreplatform.spiceservice.household.repository.HouseholdRepository;
import com.mdtlabs.coreplatform.spiceservice.household.service.HouseholdService;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 * 
 */
@Service
public class HouseholdServiceImpl implements HouseholdService  {
    
    @Autowired
    private HouseholdRepository householdRepository;

    @Autowired
    private HouseholdMemberRepository householdMemberRepository;

    private ModelMapper modelMapper = new ModelMapper();

    @Override
    public Household createHousehold(HouseholdDTO householdDTO) {
        Household household = modelMapper.map(householdDTO, Household.class);
        householdRepository.save(household);
        return household;
    }

    @Override
    public HouseholdMember createHouseholdMember(HouseholdMember householdMember) {
        return householdMemberRepository.save(householdMember);
    }
    
}

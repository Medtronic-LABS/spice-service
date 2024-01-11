package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;

/**
 * <p>
 * This an interface class for organization module you can implemented this class in any
 * class.
 * </p>
 *
 * @author Karthick M created on Dec 30, 2023
 */
public interface CountryService {
    
    /**
     * Creates country
     * 
     * @param request
     * @return Country
     */
    Country createCountry(CountryRequestDTO request);

    /**
     * Adds admin to region
     * 
     * @param request
     * @return UserResponseDTO
     */
    UserResponseDTO addRegionAdmin(UserRequestDTO request);

    /**
     * Updates region admin.
     * 
     * @param request
     * @return UserResponseDTO
     */
    UserResponseDTO updateRegionAdmin(UserRequestDTO request);

    /**
     * Removes admin from county
     * 
     * @param request
     * @return UserResponseDTO
     */
    UserResponseDTO removeAdmin(SearchRequestDTO request);

    /**
     * Gets county details
     * 
     * @param request
     * @return CountryDTO
     */
    CountryDTO getCountryDetails(SearchRequestDTO request);

    /**
     * Updates county.
     * 
     * @param request
     * @return Country
     */
    Country updateCountry(CountryRequestDTO request);
}

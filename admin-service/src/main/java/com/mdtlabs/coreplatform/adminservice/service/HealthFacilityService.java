package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFaclilityDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * <p>
 * This an interface class for organization module you can implemented this class in any
 * class.
 * </p>
 *
 * @author Karthick M created on Dec 30, 2023
 */
public interface HealthFacilityService {

    /**
     * Creates a health facility
     * 
     * @param request
     * @return HealthFacility
     */
    HealthFacility createHealthFacility(HealthFacilityRequestDTO request);

    /**
     * Adds user to health facility 
     * 
     * @param request
     * @return UserResponseDTO
     */
    UserResponseDTO addHealthFacilityUser(UserRequestDTO request);

    /**
     * Updates Healthfacility user
     * 
     * @param request
     * @return UserResponseDTO
     */
    UserResponseDTO updateHealthFacilityUser(UserRequestDTO request);

    /**
     * Gets a health facility details
     * 
     * @param request
     * @return HealthFaclilityDTO
     */
    HealthFaclilityDTO getHealthFacilityDetails(SearchRequestDTO request);

    /**
     * Gets all health facilities
     * 
     * @param request
     * @return ResponseListDTO<HealthFaclilityDTO>
     */
    ResponseListDTO<HealthFaclilityDTO> getHealthFacilities(SearchRequestDTO request);

    /**
     * Updates health facility
     * 
     * @param request
     * @return HealthFacility
     */
    HealthFacility updateHealthFacility(HealthFacilityRequestDTO request);

    /**
     * Deletes health facility
     * 
     * @param request
     * @return UserResponseDTO
     */
    UserResponseDTO deleteHealthFacilityAdmin(SearchRequestDTO request);

    
}

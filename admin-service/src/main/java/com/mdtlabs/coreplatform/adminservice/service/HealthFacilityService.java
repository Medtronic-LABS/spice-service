package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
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
    HealthFacilityDTO getHealthFacilityDetails(SearchRequestDTO request);

    /**
     * Gets all health facilities
     * 
     * @param request
     * @return ResponseListDTO<HealthFaclilityDTO>
     */
    ResponseListDTO<HealthFacilityDTO> getHealthFacilities(SearchRequestDTO request);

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

    /**
     * Gets list of health facilites by countryId.
     * 
     * @param countryId
     * @return List<HealthFacilityDTO>
     */
    List<HealthFacilityDTO> getHealthFacilitiesByCountryId(Long countryId);

    /**
     * Gets healthfacility by tenants.
     * 
     * @param tenantIds
     * @return List<HealthFacilityDTO>
     */
    List<HealthFacilityDTO> getHealthFacilitiesByTenants(List<Long> tenantIds);

    /**
     * Gets  healthfacility by chiefdoms
     * 
     * @param chiefdomId
     * @return List<HealthFacilityDTO>
     */
    List<HealthFacilityDTO> getHealthFacilitiesByChiefdomId(Long chiefdomId);

    /**
     * Gets a villages by facility.
     * 
     * @param tenantIds
     * @return List<VillageDTO>
     */
    List<VillageDTO> getVillagesByFacility(List<Long> tenantIds);

    /**
     * Fetches all health facilities from the database that are not deleted and are active.
     * Then maps the HealthFacility entity to HealthFacilityDTO and returns a list of HealthFacilityDTO.
     *
     * @return List<HealthFacilityDTO> - Returns a list of HealthFacilityDTO representing all active and non-deleted health facilities.
     */
    List<HealthFacilityDTO> getAllHealthFacilities();

    /**
     * Fetches all health facilities by district id from the database that are not deleted and are active.
     * Then maps the HealthFacility entity to HealthFacilityDTO and returns a list of HealthFacilityDTO.
     *
     * @return List<HealthFacilityDTO> - Returns a list of HealthFacilityDTO representing all active and non-deleted health facilities.
     */
    List<HealthFacilityDTO> getAllHealthFacilitiesByDistrictId(SearchRequestDTO requestDTO);
    
    /**
     * Deletes a health facility.
     * 
     * @param request
     * @return
     */
    String deleteHealthFacility(SearchRequestDTO request);

    /**
     * Gets health facility by fhir id.
     *
     * @param requestDTO
     * @return HealthFacilityRequestDTO
     */
    HealthFacilityRequestDTO getHealthFacilityByFhirId(RequestDTO requestDTO);
}

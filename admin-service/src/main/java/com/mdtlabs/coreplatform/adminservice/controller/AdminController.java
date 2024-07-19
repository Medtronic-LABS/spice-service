package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RequestDTO;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * <p>
 * The AdminController class is a REST controller that handles requests related to Admin.
 * </p>
 *
 * @author Karthick M
 */
@RestController
@RequestMapping
public class AdminController {

    @Autowired
    private HealthFacilityService healthFacilityService;

    @Autowired
    private CountryService countryService;

    
    /**
     * <p>
     * This method is used to add a new Country.
     * </p>
     *
     * @param country - country dto
     * @return Country Entity.
     */
    @PostMapping("/country/create")
    public Country createCountry(@RequestBody CountryRequestDTO request) {
        return countryService.createCountry(request);
    }

    /**
     * <p>
     * Used to update a country detail like name, etc.
     * </p>
     *
     * @param country - country entity
     * @return country - Entity
     */
    @PutMapping("/country/update")
    public SuccessResponse<Country> updateCountry(@RequestBody CountryRequestDTO request) {
        Logger.logInfo("Updates a Country");
        countryService.updateCountry(request);
        return new SuccessResponse<>(SuccessCode.COUNTRY_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to retrieve single country details using country Id.
     * </p>
     *
     * @param countryId - country id
     * @return Country Entity
     */
    @PostMapping("/country/details")
    public SuccessResponse<CountryDTO> getCountryById(@RequestBody SearchRequestDTO request) {
        Logger.logInfo("Getting a Country details by on ID");
        return new SuccessResponse<>(SuccessCode.GET_COUNTRY,
                countryService.getCountryDetails(request), HttpStatus.OK);
    }

    /**
     * <p>
     * Adds an region admin user.
     * </p>
     *
     * @param user - user details
     * @return User - user entity.
     */
    @PostMapping("/country/user-add")
    public SuccessResponse<UserResponseDTO> addRegionAdmin(@RequestBody UserRequestDTO request) {
        countryService.addRegionAdmin(request);
        return new SuccessResponse<>(SuccessCode.REGION_ADMIN_SAVE, HttpStatus.CREATED);
    }

    /**
     * <p>
     * Updates an region admin user.
     * </p>
     *
     * @param user - updated user details
     * @return User - User entity
     */
    @PutMapping("/country/user-update")
    public SuccessResponse<UserResponseDTO> updateRegionAdmin(@RequestBody UserRequestDTO request) {
        countryService.updateRegionAdmin(request);
        return new SuccessResponse<>(SuccessCode.REGION_ADMIN_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * To remove an region admin user.
     * </p>
     *
     * @param requestDto - request data containing user Id and tenantId.
     * @return User - user entity
     */
    @DeleteMapping("/country/user-remove")
    public SuccessResponse<UserResponseDTO> removeRegionAdmin(@RequestBody SearchRequestDTO request) {
        countryService.removeAdmin(request);
        return  new SuccessResponse<>(SuccessCode.REGION_ADMIN_DELETE, HttpStatus.OK);
    }


    /**
     * <p>
     * To add a new HealthFacility.
     * </p>
     *
     * @param HealthFacility - eHealthFacility ntity
     * @return HealthFacility entity
     */
    @PostMapping("/healthfacility/create")
    public HealthFacility addHealthFacility(@RequestBody HealthFacilityRequestDTO request) {
        return healthFacilityService.createHealthFacility(request);
    }


    /**
     * <p>
     * To update a HealthFacility details.
     * </p>
     *
     * @param HealthFacility entity
     * @return HealthFacility entity
     */
    @PutMapping("/healthfacility/update")
    public SuccessResponse<HealthFacility> updateHealthFacility(@RequestBody HealthFacilityRequestDTO request) {
        healthFacilityService.updateHealthFacility(request);
        return new SuccessResponse<>(SuccessCode.HEALTH_FACILITY_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * Get HealthFacility list based on organization id.
     * </p>
     *
     * @param requestDto - request data containing search term, pagination details,
     *                   etc.,
     * @return List(HealthFacility) - List of HealthFacility Entities
     */
    @PostMapping("/healthfacility/list")
    public SuccessResponse<HealthFacilityDTO> getHealthFacilityList(@RequestBody SearchRequestDTO requestDto) {
        ResponseListDTO<HealthFacilityDTO> response = healthFacilityService.getHealthFacilities(requestDto);
        return new SuccessResponse<>(SuccessCode.GET_HEALTH_FACILITY, response.getData(), response.getTotalCount(), HttpStatus.OK);
    }

    /**
     * <p>
     * Get HealthFacility list based on organization id.
     * </p>
     *
     * @param requestDto - request data containing search term, pagination details, etc.,
     * @return List(HealthFacility) - List of HealthFacility Entities
     */
    @PostMapping("/health-facility/cfr-list")
    public ResponseEntity<ResponseListDTO<HealthFacilityDTO>> getHealthFacilityListForCfr(@RequestBody SearchRequestDTO requestDto) {
        ResponseListDTO<HealthFacilityDTO> response = healthFacilityService.getHealthFacilities(requestDto);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetches all health facilities.
     *
     * @return List<HealthFacilityDTO> - Returns a list of HealthFacilityDTO representing all health facilities.
     */
    @PostMapping("/healthfacilities-by-district-id")
    public SuccessResponse<HealthFacilityDTO> getAllHealthFacilities(@RequestBody SearchRequestDTO requestDto) {
        List<HealthFacilityDTO> healthFacilityDTOS = healthFacilityService.getAllHealthFacilitiesByDistrictId(requestDto);
        return new SuccessResponse<>(SuccessCode.GET_HEALTH_FACILITIES_BY_DISTRICT_ID,
                healthFacilityDTOS,
                Long.valueOf(healthFacilityDTOS.size()),
                HttpStatus.OK);
    }

    /**
     * <p>
     * Get a HealthFacility details based on its id and TenantId.
     * </p>
     *
     * @param requestDto - rquest data containing id and tenantID
     * @return HealthFacilityDetailsDTO - HealthFacility details
     */
    @PostMapping("/healthfacility/details")
    public SuccessResponse<HealthFacilityDTO> getHealthFacilityDetails(@RequestBody SearchRequestDTO requestDto) {
        return new SuccessResponse<>(SuccessCode.GET_HEALTH_FACILITY, healthFacilityService.getHealthFacilityDetails(requestDto), HttpStatus.OK);
    }


    /**
     * Fetches a HealthFacility by its FHIR ID.
     *
     * @param requestDTO - A SearchRequestDTO object containing the FHIR ID of the HealthFacility to be fetched.
     * @return HealthFacilityRequestDTO - A HealthFacilityRequestDTO object representing the HealthFacility with the given FHIR ID.
     */
    @PostMapping("/healthfacility/details-by-fhir-id")
    public HealthFacilityRequestDTO getHealthFacilityByFhirId(@RequestBody RequestDTO requestDTO) {
        return healthFacilityService.getHealthFacilityByFhirId(requestDTO);
    }

    /**
     * <p>
     * To add HealthFacility admin user.
     * </p>
     *
     * @param user - account admin user details
     * @return User - User entity
     */
    @PostMapping("/healthfacility/user-add")
    public SuccessResponse<UserResponseDTO> addHealthFacilityUser(@RequestBody UserRequestDTO user) {
        healthFacilityService.addHealthFacilityUser(user);
        return new SuccessResponse<>(Objects.isNull(user.getTenantId()) ? SuccessCode.SUPER_ADMIN_SAVE : SuccessCode.HEALTH_FACILITY_ADMIN_SAVE,
                HttpStatus.CREATED);
    }

    /**
     * <p>
     * To update HealthFacility admin user.
     * </p>
     *
     * @param user - updated user details
     * @return User - user entity
     */
    @PutMapping("/healthfacility/user-update")
    public SuccessResponse<UserResponseDTO> updateHealthfacilityAdmin(@RequestBody UserRequestDTO user) {
        healthFacilityService.updateHealthFacilityUser(user);
        return new SuccessResponse<>(SuccessCode.HEALTH_FACILITY_ADMIN_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * To delete HealthFacility admin user.
     * </p>
     *
     * @param requestDto - request data containing user id and tenantId.
     * @return Boolean
     */
    @PostMapping("/healthfacility/user-remove")
    public SuccessResponse<UserResponseDTO> deleteHealthFacilityAdmin(@RequestBody SearchRequestDTO request) {
        healthFacilityService.deleteHealthFacilityAdmin(request);
        return new SuccessResponse<>(SuccessCode.HEALTH_FACILITY_ADMIN_REMOVE, HttpStatus.OK);
    }

    /**
     * <p>
     * Get HealthFacility list based on country id.
     * </p>
     *
     * @param countryId
     * @return List(HealthFacility) - List of HealthFacility Entities
     */
    @PostMapping("/healthfacility/country-list/{countryId}")
    public List<HealthFacilityDTO> getHealthFacilitiesByCountry(@PathVariable("countryId") Long countryId) {
        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByCountryId(countryId);
        return response;
    }


    /**
     * <p>
     * Get HealthFacility list based on chiefdom id.
     * </p>
     *
     * @param chiefdomId 
     * @return List(HealthFacility) - List of HealthFacility Entities
     */
    @PostMapping("/healthfacility/chiefdom-list/{chiefdomId}")
    public List<HealthFacilityDTO> getHealthFacilitiesByChiefdom(@PathVariable("chiefdomId") Long chiefdomId) {
        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByChiefdomId(chiefdomId);
        return response;
    }

    /**
     * <p>
     * Get HealthFacility list based on organization id.
     * </p>
     *
     * @param requestDto - request data containing search term, pagination details,
     *                   etc.,
     * @return List(HealthFacility) - List of HealthFacility Entities
     */
    @PostMapping("/healthfacility/tenants-list")
    public List<HealthFacilityDTO> getHealthFacilitiesByTenants(@RequestBody List<Long> tenantIds) {
        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByTenants(tenantIds);
        return response;
    }

    /**
     * <p>
     * Get HealthFacility list based on organization id.
     * </p>
     *
     * @param requestDto - request data containing search term, pagination details,
     *                   etc.,
     * @return List(HealthFacility) - List of HealthFacility Entities
     */
    @PostMapping("/healthfacility/villages-list")
    public SuccessResponse<VillageDTO> getVillagesByTenants(@RequestBody SearchRequestDTO request) {
        List<VillageDTO> response = healthFacilityService.getVillagesByFacility(request.getTenantIds());
        return new SuccessResponse<>(SuccessCode.GET_VILLAGE_LIST, response, HttpStatus.OK);
    }

    /**
     * <p>
     * To add a new HealthFacility.
     * </p>
     *
     * @param HealthFacility - eHealthFacility ntity
     * @return HealthFacility entity
     */
    @PostMapping("/healthfacility/delete")
    public ResponseEntity<String> deleteHealthFacility(@RequestBody SearchRequestDTO request) {
        return new ResponseEntity<>(healthFacilityService.deleteHealthFacility(request), HttpStatus.OK);
    }
    

}
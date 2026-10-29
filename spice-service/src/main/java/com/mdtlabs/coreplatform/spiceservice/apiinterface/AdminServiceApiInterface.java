package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestCustomizationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RegionCustomizationDTO;
import org.springframework.cloud.openfeign.FeignClient;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.AdminServiceApiResponse;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CountryCustomization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Program;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.WorkflowCustomization;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.DistrictDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.ChiefdomDTO;
import com.mdtlabs.coreplatform.spiceservice.FeignConfig;

/**
 * Feign client interface for making API calls to the admin-service.
 * <p>
 * This interface defines methods for interacting with various endpoints of the admin-service,
 * facilitating operations such as fetching health facilities by geographical divisions and
 * retrieving clinical workflows.
 * </p>
 */
@FeignClient(name = "admin-service", url = "${app.admin-service}", configuration = FeignConfig.class)
public interface AdminServiceApiInterface {

    /**
     * Fetches a list of health facilities by country ID.
     * <p>
     * This method communicates with the admin-service to retrieve health facilities
     * located within a specified country, identified by its unique country ID.
     * </p>
     *
     * @param token     The authorization token.
     * @param client    The client information.
     * @param countryId The unique identifier of the country.
     * @return A list of {@link HealthFacilityDTO} representing the health facilities in the specified country.
     */
    @PostMapping("/healthfacility/country-list/{countryId}")
    List<HealthFacilityDTO> getHealthFacilitiesByCountry(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @PathVariable("countryId") Long countryId);

    /**
     * Fetches a list of health facilities by chiefdom ID.
     * <p>
     * This method communicates with the admin-service to retrieve health facilities
     * located within a specified chiefdom, identified by its unique chiefdom ID.
     * </p>
     *
     * @param token      The authorization token.
     * @param client     The client information.
     * @param chiefdomId The unique identifier of the chiefdom.
     * @return A list of {@link HealthFacilityDTO} representing the health facilities in the specified chiefdom.
     */
    @PostMapping("/healthfacility/chiefdom-list/{chiefdomId}")
    List<HealthFacilityDTO> getHealthFacilitiesByChiefdom(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @PathVariable("chiefdomId") Long chiefdomId);

    /**
     * Health facilities across multiple chiefdoms (active, not deleted).
     */
    @PostMapping("/healthfacility/chiefdom-list-by-ids")
    List<HealthFacilityDTO> getHealthFacilitiesByChiefdomIds(@RequestHeader("Authorization") String token,
                                                             @RequestHeader("client") String client,
                                                             @RequestBody List<Long> chiefdomIds);

    /**
     * Health facilities across multiple districts (active, not deleted).
     */
    @PostMapping("/healthfacility/district-list-by-ids")
    List<HealthFacilityDTO> getHealthFacilitiesByDistrictIds(@RequestHeader("Authorization") String token,
                                                             @RequestHeader("client") String client,
                                                             @RequestBody List<Long> districtIds);

    /**
     * Fetches a list of health facilities by tenant IDs.
     * <p>
     * This method communicates with the admin-service to retrieve health facilities
     * associated with specified tenant IDs.
     * </p>
     *
     * @param token  The authorization token.
     * @param client The client information.
     * @param ids    The list of tenant IDs.
     * @return A list of {@link HealthFacilityDTO} representing the health facilities associated with the specified tenants.
     */
    @PostMapping("/healthfacility/tenants-list")
    List<HealthFacilityDTO> getHealthFacilitiesByTenants(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody List<Long> ids);

    /**
     * Fetches a list of health facilities by tenant ID.
     * <p>
     * This method communicates with the admin-service to retrieve health facilities
     * associated with specified tenant IDs.
     * </p>
     *
     * @param token  The authorization token.
     * @param client The client information.
     * @return A list of {@link HealthFacilityDTO} representing the health facilities associated with the specified tenants.
     */
    @PostMapping("/health-facility/all/{tenantId}")
    List<HealthFacilityDTO> getAllHealthFacilitiesByTenantId(@RequestHeader("Authorization") String token,
                                                             @RequestHeader("client") String client,
                                                             @PathVariable("tenantId") Long tenantId);

    /**
     * Retrieves a list of villages by district.
     * <p>
     * This endpoint communicates with the admin-service to retrieve villages located within a specified district.
     * The district is identified by its unique ID provided in the request body.
     * </p>
     *
     * @param token   The authorization token provided in the "Authorization" header.
     * @param client  The client information provided in the "client" header.
     * @param request A map containing the district ID with the key as "districtId".
     * @return A list of {@link VillageDTO} representing the villages in the specified district.
     */
    @PostMapping("/district/villages-list")
    List<VillageDTO> getVillageByDistrict(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody Map<String, Long> request);

    /**
     * Retrieves a list of sub villages by district.
     * <p>
     * This endpoint communicates with the admin-service to retrieve sub villages located within a specified district.
     * The district is identified by its unique ID provided in the request body.
     * </p>
     *
     * @param token   The authorization token provided in the "Authorization" header.
     * @param client  The client information provided in the "client" header.
     * @param request A map containing the district ID with the key as "districtId".
     * @return A list of {@link SubVillageDTO} representing the sub villages in the specified district.
     */
    @PostMapping("/district/sub-villages-list")
    List<SubVillageDTO> getSubVillageByDistrict(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody Map<String, Long> request);

    /**
     * Retrieves a list of villages by their IDs.
     * <p>
     * This endpoint communicates with the admin-service to retrieve villages based on a list of village IDs provided in the request body.
     * </p>
     *
     * @param token   The authorization token provided in the "Authorization" header.
     * @param client  The client information provided in the "client" header.
     * @param request A list of village IDs for which the details are to be retrieved.
     * @return A list of {@link VillageDTO} representing the details of the specified villages.
     */
    @PostMapping("/villages-by-ids")
    List<VillageDTO> getVillageByIds(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody List<Long> request);

    /**
     * Retrieves a list of all health facilities.
     * <p>
     * This endpoint communicates with the admin-service to retrieve all health facilities without any filtering criteria.
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param client        The client information provided in the "client" header.
     * @return A list of {@link HealthFacilityDTO} representing all health facilities.
     */
    @PostMapping("/healthfacility/all")
    List<HealthFacilityDTO> getAllHealthFacilities(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                   @RequestHeader(Constants.CLIENT) String client);

    /**
     * Retrieves a list of clinical workflows by their IDs.
     * <p>
     * This endpoint communicates with the admin-service to retrieve clinical workflows based on a list of workflow IDs provided in the request body.
     * </p>
     *
     * @param token  The authorization token provided in the "Authorization" header.
     * @param client The client information provided in the "client" header.
     * @param ids    A list of clinical workflow IDs for which the details are to be retrieved.
     * @return A list of {@link ClinicalWorkflow} representing the details of the specified clinical workflows.
     */
    @PostMapping("/clinical-workflow/get-workflows")
    List<ClinicalWorkflow> getClinicalWorkflows(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody List<Long> ids);                                       

    /**
     * <p>
     * This method retrives a list of Village Ids that are linked to the given HealthFacility.
     * </p>
     *
     * @param authorization  The authorization token provided in the "Authorization" header.
     * @param client The client information provided in the "client" header.
     * @param tenantId  The tenant ID of the HealthFacility
     * @return A list of {@link Long} representing villages that are linked to a HealthFacility.
     */
    @PostMapping("/healthfacility/villages/id")
    List<Long> getFacilityVillagesByTenantId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                             @RequestHeader(Constants.CLIENT) String client,
                                             @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId);


    /**
     * <p>
     * Gets list of customizations.
     * </p>
     *
     * @param authorization  The authorization token provided in the "Authorization" header.
     * @param client The client information provided in the "client" header.
     * @param category category of the region customization
     * @return {@link List} List of RegionCustomizations
     */
    @PostMapping("/region-customization/static-data/get-list/{category}")
    public List<RegionCustomizationDTO> getRegionCustomizationsByCategory(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                                          @RequestHeader(Constants.CLIENT) String client,
                                                                          @PathVariable(Constants.CATEGORY) String category);
    @PostMapping("/program/get-by-healthfacility-ids")
    public List<Program> getPrograms(@RequestHeader("Authorization") String token, @RequestHeader("client") String client,
                        @RequestBody List<Long> ids);

    @PostMapping("/workflow-customization/static-data/get-list")
    public List<WorkflowCustomization> getWorkflowCustomization(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody SearchRequestDTO request);

    @PostMapping("/country-customization/static-data/get-list/{cultureId}")
    public List<CountryCustomization> getCountryCustomizations(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") long tenantId, @PathVariable("cultureId") Long cultureId);

    @PostMapping("/country-customization/static-data/get-list/{cultureId}/{category}")
    public List<CountryCustomization> getCountryCustomizationsByCategory(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") long tenantId, @PathVariable("cultureId") Long cultureId, @PathVariable(Constants.CATEGORY) String category);

    @PostMapping("/clinical-workflow/get-all-workflows")
    public List<ClinicalWorkflow> getUnSelectedClinicalWorkFlows(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody List<Long> ids);

    @PostMapping("/healthfacility/{tenantId}")
    HealthFacility getHealthFacilitiy(@RequestHeader(Constants.AUTHORIZATION) String authorization, @RequestHeader("TenantId") Long headerTenantId, @PathVariable("tenantId") Long tenantId);

    @PostMapping("/data/chiefdoms/{countryId}")
    List<ChiefdomDTO> getChiefdomsByCountryId(@RequestHeader(Constants.AUTHORIZATION) String authorization, @RequestHeader("TenantId") Long tenantId, @PathVariable("countryId") Long countryId);
    
    @PostMapping("/data/districts/{countryId}")
    List<DistrictDTO> getDistrictsByCountryId(@RequestHeader(Constants.AUTHORIZATION) String authorization, @RequestHeader("TenantId") Long tenantId, @PathVariable("countryId") Long countryId);

    /**
     * Districts for the given IDs, scoped to country (for static data / user village footprint).
     */
    @PostMapping("/data/districts-by-ids/{countryId}")
    List<DistrictDTO> getDistrictsByIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                        @RequestHeader("TenantId") Long tenantId,
                                        @PathVariable("countryId") Long countryId,
                                        @RequestBody List<Long> districtIds);

    /**
     * Chiefdoms for the given IDs, scoped to country (for static data / user village footprint).
     */
    @PostMapping("/data/chiefdoms-by-ids/{countryId}")
    List<ChiefdomDTO> getChiefdomsByIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                        @RequestHeader("TenantId") Long tenantId,
                                        @PathVariable("countryId") Long countryId,
                                        @RequestBody List<Long> chiefdomIds);

    /**
     * All chiefdoms belonging to the given districts, scoped to country (for telecounselor
     * roles whose static data is scoped to assigned districts rather than a health facility).
     */
    @PostMapping("/data/chiefdoms-by-district-ids/{countryId}")
    List<ChiefdomDTO> getChiefdomsByDistrictIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                @RequestHeader("TenantId") Long tenantId,
                                                @PathVariable("countryId") Long countryId,
                                                @RequestBody List<Long> districtIds);

    /**
     * Villages within the given chiefdoms, scoped to country.
     * <p>
     * Used by the static-data flow for users whose allocation is at the chiefdom level
     * rather than via {@code user_village} or via a health facility (e.g. HE role).
     * </p>
     */
    @PostMapping("/data/villages-by-chiefdom-ids/{countryId}")
    List<VillageDTO> getVillagesByChiefdomIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                              @RequestHeader("TenantId") Long tenantId,
                                              @PathVariable("countryId") Long countryId,
                                              @RequestBody List<Long> chiefdomIds);


    /**
     * <p>
     * This method used to get all the lab tests based on search param.
     * </p>
     *
     * @param authorization  The authorization token provided in the "Authorization" header.
     * @param client The client information provided in the "client" header.
     * @return  {@link LabTestCustomizationDTO} Contains Lab test customization details.
     */
    @PostMapping("/lab-test-customization/search")
    public LabTestCustomizationDTO getLabTestCustomization(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                           @RequestHeader(Constants.CLIENT) String client, @RequestBody SearchRequestDTO request);

    /**
     * <p>
     * This method used to get all villages based on the country
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param client        The client information provided in the "client" header.
     * @param countryId     The id of country
     * @return {@link List} List of Villages
     */
    @PostMapping("/data/villages/{countryId}")
    List<VillageDTO> getVillagesByCountryId(@RequestHeader(Constants.AUTHORIZATION) String authorization, @RequestHeader(Constants.CLIENT) String client, @PathVariable("countryId") Long countryId);

    /**
     * <p>
     * This method used to get all medications based on the ids given
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param client        The client information provided in the "client" header.
     * @param ids           The ids of medication given
     * @return {@link Map} Map of List of medication id and medication details is returned.
     */
    @PostMapping("/medication/details-by-ids")
    Map<Long, MedicationDTO> getMedicationDetailsByIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                       @RequestHeader(Constants.CLIENT) String client,
                                                       @RequestBody List<Long> ids);

    /**
     * Creates a new Shasthya Shebika (SS) with sub-village assignments.
     * <p>
     * This method communicates with the admin-service to create a new SS record
     * along with assigning multiple sub-villages to the SS.
     * </p>
     * <p>
     * Requirements:
     * - assignmentDTO.shasthyaKormiId must reference a valid user.id from the user table (FK constraint)
     * - SS ID must be unique per SK user
     * - Sub-villages must be available (not assigned to another SS)
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param tenantId      The tenant ID provided in the "TenantId" header.
     * @param assignmentDTO The DTO containing SS details and sub-village assignments.
     *                      shasthyaKormiId must be a valid user.id.
     * @return A {@link ShasthyaShebikaDTO} representing the created Shasthya Shebika with assigned sub-villages.
     */
    @PostMapping("/shasthya-shebika/create")
    ShasthyaShebikaDTO createShasthyaShebika(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                             @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
                                             @RequestBody ShasthyaShebikaAssignmentDTO assignmentDTO);

    /**
     * Updates an existing Shasthya Shebika (SS) and reassigns sub-villages.
     * <p>
     * This method communicates with the admin-service to update SS details
     * and reassign sub-villages to the SS.
     * </p>
     * <p>
     * Requirements:
     * - assignmentDTO.shasthyaKormiId must reference a valid user.id from the user table (FK constraint)
     * - If SS ID or SK user ID is changed, the new combination must be unique
     * - Sub-villages must be available (not assigned to another SS)
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param tenantId      The tenant ID provided in the "TenantId" header.
     * @param id            The unique identifier of the SS to update.
     * @param assignmentDTO The DTO containing updated SS details and new sub-village assignments.
     *                      shasthyaKormiId must be a valid user.id.
     * @return A {@link ShasthyaShebikaDTO} representing the updated Shasthya Shebika with current sub-village assignments.
     */
    @PutMapping("/shasthya-shebika/update/{id}")
    ShasthyaShebikaDTO updateShasthyaShebika(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                             @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
                                             @PathVariable("id") Long id,
                                             @RequestBody ShasthyaShebikaAssignmentDTO assignmentDTO);

    /**
     * Removes (soft deletes) one or more Shasthya Shebikas (SS).
     * <p>
     * This method communicates with the admin-service to perform a soft delete
     * operation on the specified SS records.
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param tenantId      The tenant ID provided in the "TenantId" header.
     * @param ssIds         List of SS IDs to remove (soft delete).
     * @return A void response indicating successful deletion.
     */
    @PutMapping("/shasthya-shebika/remove")
    Void removeShasthyaShebika(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                               @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
                               @RequestBody List<Long> ssIds);

    /**
     * Retrieves all Shasthya Shebikas (SS) assigned to a single Shasthya Kormi (SK) user.
     * <p>
     * This method communicates with the admin-service to retrieve SS records for a single SK user.
     * </p>
     *
     * @param authorization    The authorization token provided in the "Authorization" header.
     * @param tenantId         The tenant ID provided in the "TenantId" header.
     * @param shasthyaKormiId  The Shasthya Kormi user ID to fetch SS for.
     * @return A list of {@link ShasthyaShebikaDTO} assigned to the SK user.
     */
    @GetMapping("/shasthya-shebika/by-shasthya-kormi-id/{shasthyaKormiId}")
    List<ShasthyaShebikaDTO> getShasthyaShebikasByShasthyaKormiId(
            @RequestHeader(Constants.AUTHORIZATION) String authorization,
            @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
            @PathVariable("shasthyaKormiId") Long shasthyaKormiId);

    /**
     * Batch: Shasthya Shebikas per Shasthya Kormi user id (admin {@code ApiResponse} body maps kormi id → SS list).
     */
    @PostMapping("/shasthya-shebika/by-shasthya-kormi-id")
    AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> getShasthyaShebikasByShasthyaKormiIds(
            @RequestHeader(Constants.AUTHORIZATION) String authorization,
            @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
            @RequestBody List<Long> shasthyaKormiIds);

    /**
     * Retrieves all sub-villages assigned to a specific Shasthya Shebika (SS).
     * <p>
     * This method communicates with the admin-service to retrieve detailed information
     * about all sub-villages currently assigned to the specified SS.
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param tenantId      The tenant ID provided in the "TenantId" header.
     * @param id            The unique identifier of the Shasthya Shebika.
     * @return A {@link List} of {@link SubVillageDTO} representing all sub-villages assigned to the SS.
     */
    @GetMapping("/shasthya-shebika/{id}/sub-villages")
    List<SubVillageDTO> getSubVillagesByShasthyaShebikaId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                          @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
                                                          @PathVariable("id") Long id);
     
     /**                                                     * <p>
     * This method used to get all sub villages based on the village IDs
     * </p>
     *
     * @param authorization The authorization token provided in the "Authorization" header.
     * @param client        The client information provided in the "client" header.
     * @param villageIds     The list of village IDs for which sub villages are to be retrieved.
     * @return {@link Map} Map of village ID to list of SubVillageDTO is returned.
     */
    @PostMapping("/sub-villages-by-village-ids")
    Map<Long, List<SubVillageDTO>> getSubVillagesByVillageIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                              @RequestHeader(Constants.CLIENT) String client,
                                                              @RequestBody List<Long> villageIds);

    /**
     * Retrieves a country by its unique identifier.
     * <p>
     * This method communicates with the admin-service to fetch country details for the given ID.
     * </p>
     *
     * @param token    The authorization token provided in the "Authorization" header.
     * @param tenantId The tenant ID provided in the "TenantId" header.
     * @param id       The unique identifier of the country.
     * @return A {@link Country} representing the requested country.
     */
    @GetMapping("/data/get-country/{id}")
    Country getCountryById(@RequestHeader("Authorization") String token,
                           @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);

    /**
     * Retrieves all divisions for a country by country ID.
     * <p>
     * This method communicates with the admin-service to fetch divisions belonging to the specified country.
     * </p>
     *
     * @param token    The authorization token provided in the "Authorization" header.
     * @param tenantId The tenant ID provided in the "TenantId" header.
     * @param id       The unique identifier of the country whose divisions are requested.
     * @return A {@link List} of {@link Division} for the specified country.
     */
    @GetMapping(value = "/data/division-list/{id}")
    List<Division> getDivisionByCountryId(@RequestHeader("Authorization") String token,
                                          @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);

    /**
     * True only when the five locations exist and form one Division → District → Upazila → Union → Village chain.
     */
    @GetMapping("/regions/validate-hierarchy")
    Boolean validateRegionHierarchy(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                    @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
                                    @RequestParam("divisionId") Long divisionId,
                                    @RequestParam("districtId") Long districtId,
                                    @RequestParam("upazilaId") Long upazilaId,
                                    @RequestParam("unionId") Long unionId,
                                    @RequestParam("villageId") Long villageId);

    /**
     * Shasthya Shebika names by id in one call (unknown ids omitted).
     */
    @PostMapping("/shasthya-shebika/names-by-ids")
    Map<Long, String> getShasthyaShebikaNamesByIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                   @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
                                                   @RequestBody List<Long> ids);
}

package com.mdtlabs.coreplatform.spiceservice;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mdtlabs.coreplatform.common.model.dto.spice.LabTestResultDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SearchRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.OtherMedicationDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.AccountCustomization;
import com.mdtlabs.coreplatform.common.model.entity.spice.AccountWorkflow;
import com.mdtlabs.coreplatform.common.model.entity.spice.LabTest;
import com.mdtlabs.coreplatform.common.model.entity.spice.Medication;
import com.mdtlabs.coreplatform.common.model.entity.spice.RegionCustomization;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.Account;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.County;
import com.mdtlabs.coreplatform.common.model.entity.Program;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.model.entity.Subcounty;
import io.swagger.v3.oas.annotations.parameters.RequestBody;

/**
 * This interface is used to access admin service APIs.
 *
 * @author Niraimathi S created on Feb 07, 2023
 *
 */
@FeignClient(name = "admin-service", url = "${app.adminService}")
public interface AdminApiInterface {

    @GetMapping("/medication/other-medication/{countryId}")
    public ResponseEntity<OtherMedicationDTO> getOtherMedication(@RequestHeader("Authorization") String token,
                                                                 @RequestHeader("TenantId") Long tenantId, @PathVariable long countryId);

    @PostMapping("/medication/create")
    public ResponseEntity<List<Medication>> addMedication(@RequestHeader("Authorization") String token,
                                                          @RequestHeader("TenantId") Long tenantId, List<Medication> medications);

    @PostMapping("/medication/validate")
    public ResponseEntity<Boolean> validateMedication(@RequestHeader("Authorization") String token,
                                                      @RequestHeader("TenantId") Long tenantId, @RequestBody MedicationDTO medicationDTO);

    @PostMapping("/medication/getByName")
    public ResponseEntity<Medication> getMedicationByName(@RequestHeader("Authorization") String token,
                                                          @RequestHeader("TenantId") Long tenantId, @RequestBody RequestDTO requestDTO);

    @PostMapping("/labtest/patient-labtest/get-by-name")
    public ResponseEntity<LabTest> getLabTestByName(@RequestHeader("Authorization") String token,
                                                    @RequestHeader("TenantId") Long tenantId, @RequestBody SearchRequestDTO searchRequestDto);

    @PostMapping("/labtest/patient-labtest/get-list-by-ids")
    public ResponseEntity<List<LabTest>> getLabTestsByIds(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody Set<Long> labTestIds);

    @GetMapping("/data/get-country/{id}")
    public Country getCountryById(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);

    @GetMapping("/data/county/get/{id}")
    public County getCountyById(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);
    
    @GetMapping("/data/subcounty/{id}")
    public Subcounty getSubCountyById(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);
    
    @GetMapping("/data/get-country/name/{name}")
    public Country getCountryByName(@RequestHeader("Authorization") String token,
                                    @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "name") String name);

    @GetMapping(value = "/data/county-list/{id}")
    public List<County> getAllCountyByCountryId(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);

    @GetMapping(value = "/data/subcounty-list/{id}")
    public List<Subcounty> getAllSubCountyByCountryId(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);

    @PostMapping(value = "/site/get-sites-by-tenants")
    public List<Site> getSitesByTenantIds(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody List<Long> tenants);

    @GetMapping("/account/get-account/{id}")
    public Account getAccountById(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") long id);

    @PostMapping("/clinical-workflow/get-all-workflows")
    public List<AccountWorkflow> getAllAccountWorkFlows(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId);

    @PostMapping("/account-customization/static-data/get-list")
    public List<AccountCustomization> getAccountCustomization(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody Map<String, Object> requestData);

    @PostMapping("/region-customization/static-data/get-list/{cultureId}")
    public List<RegionCustomization> getRegionCustomizations(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") long tenantId, @PathVariable(Constants.CULTURE_ID) Long cultureId);

    @PostMapping("/region-customization/static-data/get-list/{cultureId}/{category}")
    public List<RegionCustomization> getRegionCustomizationsByCategory(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") long tenantId, @PathVariable(Constants.CULTURE_ID) Long cultureId, @PathVariable(Constants.CATEGORY) String category);

    @GetMapping("/site/get-by-ou-id/{operatingUnitId}")
    public List<Site> getSitesByOperatingUnitId(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "operatingUnitId") Long operatingUnitId);

    @PostMapping("/program/get-by-site-ids")
    public List<Program> getPrograms(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody List<Long> siteIds);

    @GetMapping(value = "/site/get-by-id/{siteId}")
    public ResponseEntity<Site> getSiteById(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable("siteId") Long siteId);

    @PostMapping(value = "/labtest/search")
    public List<LabTest> getLabtest(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody RequestDTO request);

    @GetMapping(value = "/labtest/labtest-result/{id}")
    public List<LabTestResultDTO> getLabtestResults(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable(value = "id") Long id);

    @GetMapping(value = "/site/get-by-refid/{refId}")
    public Site getSiteByRefId(@RequestHeader("Authorization") String token, @RequestHeader("TenantId") Long tenantId,
        @PathVariable("refId") String refId);

    @GetMapping(value = "/clinical-workflow/get-by-ref-id/{refId}")
    public AccountWorkflow getWorkflowByRefId(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @PathVariable("refId") String refId);
    
    @GetMapping("/site/get-sites")
    public Map<Long, String> getAllSiteIdAndName();
    
    @PostMapping("/data/get-by-country-ids")
    public List<Country> getCountries(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody Set<Long> countryIds);
    
    @PostMapping("/data/get-by-county-ids")
    public List<County> getCounties(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody Set<Long> countyIds);
    
    @PostMapping("/data/get-by-subcounty-ids")
    public List<Subcounty> getSubcounties(@RequestHeader("Authorization") String token,
        @RequestHeader("TenantId") Long tenantId, @RequestBody Set<Long> subcountyIds);
}

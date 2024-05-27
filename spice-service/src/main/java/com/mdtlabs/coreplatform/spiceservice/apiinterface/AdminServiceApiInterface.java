package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import java.util.List;
import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;

/**
 * This interface class for admin-service api calls.
 * 
 */
@FeignClient(name = "admin-service", url = "${app.admin-service}")
public interface AdminServiceApiInterface {

    @PostMapping("/healthfacility/country-list/{countryId}")
    List<HealthFacilityDTO> getHealthFacilitiesByCountry(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @PathVariable("countryId") Long countryId);
    
    @PostMapping("/healthfacility/chiefdom-list/{chiefdomId}")
    List<HealthFacilityDTO> getHealthFacilitiesByChiefdom(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @PathVariable("chiefdomId") Long chiefdomId);

    @PostMapping("/healthfacility/tenants-list")
    List<HealthFacilityDTO> getHealthFacilitiesByTenants(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody List<Long> ids);

    @PostMapping("/district/villages-list")
    List<VillageDTO> getVillageByDistrict(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody Map<String, Long> request);

    @PostMapping("/villages-by-ids")
    List<VillageDTO> getVillageByIds(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody List<Long> request);

    @PostMapping("/healthfacility/all")
    List<HealthFacilityDTO> getAllHealthFacilities(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                                @RequestHeader(Constants.CLIENT) String client);

    @PostMapping("/clinical-workflow/get-workflows")
    List<ClinicalWorkflow> getClinicalWorkflows(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody List<Long> ids);
                                                            
}

package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Culture;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.model.entity.Unit;
import com.mdtlabs.coreplatform.adminservice.service.DataService;
import com.mdtlabs.coreplatform.adminservice.service.UnitService;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;

/**
 * <p>
 * The DataContoller class is a REST controller that handles requests related to chiefdom, district.
 * </p>
 *
 * @author Karthick M
 */
@RestController
@RequestMapping
public class DataContoller {

    @Autowired
    private DataService dataService;

    @Autowired
    private UnitService unitService;

    /**
     * <p>
     * This method is used to get list of villages.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of VillageDTO Entities.
     */
    @PostMapping("/villages-list")
    public SuccessResponse<VillageDTO> getVillages(@RequestBody DataRequestDTO request) {
        Logger.logInfo("In Data Controller, getting villages list");
        List<VillageDTO> villages = dataService.getVillages(request);
        
        return new SuccessResponse<>(SuccessCode.GET_VILLAGE_LIST, villages,
            HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to get list of chiefdoms.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of ChiefdomDTO Entities.
     */
    @PostMapping("/chiefdom-list")
    public SuccessResponse<ChiefdomDTO> getChiefdoms(@RequestBody DataRequestDTO request) {
        Logger.logInfo("In Data Controller, getting villages list");
        List<ChiefdomDTO> chiefdoms = dataService.getChiefDoms(request);

        return new SuccessResponse<>(SuccessCode.GET_CHIEFDOM_LIST, chiefdoms,
            HttpStatus.OK);
    }


    /**
     * <p>
     * This method is used to get list of districts.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of DistrictDTO Entities.
     */
    @PostMapping("/district-list")
    public SuccessResponse<DistrictDTO> getDistricts(@RequestBody DataRequestDTO request) {
        Logger.logInfo("In Data Controller, getting villages list");
        List<DistrictDTO> districts = dataService.getDistricts(request);
        
        return new SuccessResponse<>(SuccessCode.GET_DISTRICT_LIST, districts,
            HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to get list of Reginons.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of Region Entities.
     */
    @PostMapping("/region-details")
    public SuccessResponse<Map<String, Object>> getRegionDetails(@RequestBody SearchRequestDTO request) {
        Logger.logInfo("In Data Controller, getting villages list");
        ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(request);
        
        return new SuccessResponse<>(SuccessCode.GET_COUNTRY, response.getData(), response.getTotalCount(),
            HttpStatus.OK);
    }

    /**
     * <p>
     * To Get API Role permissions based on serviceName
     * </p>
     *
     * @return List of ApiRolePermissions
     */
    @GetMapping("/api-role-permissions/{serviceName}")
    public List<ApiRolePermission> getApiRolePermissions(@PathVariable(value = Constants.SERVICE_NAME) String serviceName) {
        return dataService.getApiRolePermissionsByServiceName(serviceName);
    }

    /**
     * <p>
     * This method is used to get list of Reginons.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of Region Entities.
     */
    @PostMapping("/healthfacility-types")
    public SuccessResponse<HealthFacilityTypes> getHealthFacilityTypes() {
        Logger.logInfo("In Data Controller, getting health facility type list");
        List<HealthFacilityTypes> response = dataService.getHealthFacilityTypes();
        
        return new SuccessResponse<>(SuccessCode.GET_HEALTH_FACILITY_TYPES, response,HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to get list of villages.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of VillageDTO Entities.
     */
    @PostMapping("/district/villages-list")
    public List<VillageDTO> getVillagesByDistrict(@RequestBody DataRequestDTO request) {
        Logger.logInfo("In Data Controller, getting villages list");
        List<VillageDTO> villages = dataService.getVillages(request);
        
        return villages;
    }
    

    /**
     * <p>
     * This method is used to get list of villages.
     * </p>
     *
     * @param ids - List of ids.
     * @return List of VillageDTO Entities.
     */
    @PostMapping("/villages-by-ids")
    public List<VillageDTO> getVillagesByIds(@RequestBody List<Long> ids) {
        Logger.logInfo("In Data Controller, getting villages list");
        List<VillageDTO> villages = dataService.getVillagesByIds(ids);    
        return villages;
    }

    /**
     * <p>
     * This method is used to get list of Reginons.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of Region Entities.
     */
    @PostMapping("/country-codes")
    public SuccessResponse<String> getCountries() {
        Logger.logInfo("In Data Controller, getting country code list");
        List<String> response = dataService.getCountriesPhoneCodes();
        
        return new SuccessResponse<>(SuccessCode.GET_COUNTRY_CODES, response, HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to get list of Reginons.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of Region Entities.
     */
    @PostMapping("/cultures")
    public SuccessResponse<Culture> getCultures() {
        Logger.logInfo("In Data Controller, getting culture list");
        List<Culture> response = dataService.getCultures();
        
        return new SuccessResponse<>(SuccessCode.GET_CULTURES, response, HttpStatus.OK);
    }

    /**
     * This method get Units By Type.
     *
     * @param type - Unit type.
     * @return List of Unit details
     */
    @GetMapping("/unit/list/{type}")
    public List<Unit> getUnitsByType(@PathVariable("type") String type) {
        return unitService.getUnitsByType(type);
    }
}

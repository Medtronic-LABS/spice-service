package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionDataDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Culture;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;

public interface DataService {

    /**
     * <p>
     * This method is used to get list of villages.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of VillageDTO Entities.
     */
    List<VillageDTO> getVillages(DataRequestDTO request);

    /**
     * <p>
     * This method is used to get list of chiefdoms.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of ChiefdomDTO Entities.
     */
    List<ChiefdomDTO> getChiefDoms(DataRequestDTO request);


    /**
     * <p>
     * This method is used to get list of districts.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of DistrictDTO Entities.
     */
    List<DistrictDTO> getDistricts(DataRequestDTO request);


    /**
     * <p>
     * This method is used to get list of districts.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of RegionDataDTO Entities.
     */
    ResponseListDTO<Map<String, Object>> getRegionDetails(SearchRequestDTO request);

    /**
     * <p>
     * To Get API Role permissions based on serviceName
     * </p>
     *
     * @return List of ApiRolePermissions
     */
    List<ApiRolePermission> getApiRolePermissionsByServiceName(String serviceName);

    /**
     * Gets health facilty types.
     * 
     * @return List<HealthFacilityTypes>
     */
    List<HealthFacilityTypes> getHealthFacilityTypes();

    /**
     * Gets a village by ids.
     * 
     * @param ids
     * @return
     */
    List<VillageDTO> getVillagesByIds(List<Long> ids);

    /**
     * Gets countries.
     * 
     * @return List<HealthFacilityTypes>
     */
    List<String> getCountriesPhoneCodes();

    /**
     * Gets countries.
     * 
     * @return List<HealthFacilityTypes>
     */
    List<Culture> getCultures();
    
}

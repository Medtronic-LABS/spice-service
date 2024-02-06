package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.repository.ApiRolePermissionRepository;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionDataDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.DataService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

@Service
public class DataServiceImpl implements DataService {

    @Autowired
    private DistrictRepository districtRepository;

    @Autowired
    private ChiefdomRepository chiefdomRepository;

    @Autowired
    private VillageRepository villageRepository;

    @Autowired
    private ApiRolePermissionRepository apiRolePermissionRepository;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillages(DataRequestDTO request) {
        List<Village> villages = villageRepository.getVillages(request.getCountryId(), request.getDistrictId(), request.getChiefdomId(), request.getHealthFacilityId());
        List<VillageDTO> villageResponse = new ArrayList<>();
        if (!Objects.isNull(villages) && !villages.isEmpty()) {
            villageResponse = mapper.map(villages, new TypeToken<List<VillageDTO>>() {}.getType());
        }
        return villageResponse;
    }

    /**
     * {@inheritDoc}
     */
    public List<ChiefdomDTO> getChiefDoms(DataRequestDTO request) {
        List<Chiefdom> chiefdoms = chiefdomRepository.getChiefdoms(request.getCountryId(), request.getDistrictId());
        List<ChiefdomDTO> chiefdomResponse = new ArrayList<>();
        if (!Objects.isNull(chiefdoms) && !chiefdoms.isEmpty()) {
            chiefdomResponse = mapper.map(chiefdoms, new TypeToken<List<VillageDTO>>() {}.getType());
        }
        return chiefdomResponse;
    }

    /**
     * {@inheritDoc}
     */
    public List<DistrictDTO> getDistricts(DataRequestDTO request) {
        List<District> districts = districtRepository.getDistricts(request.getCountryId());
        List<DistrictDTO> districtResponse = new ArrayList<>();
        if (!Objects.isNull(districts) && !districts.isEmpty()) {
            districtResponse = mapper.map(districts, new TypeToken<List<VillageDTO>>() {}.getType());
        }
        return districtResponse;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<RegionDataDTO> getRegionDetails(SearchRequestDTO request) {
        ResponseListDTO<RegionDataDTO> response = new ResponseListDTO<>();
        String searchTerm = request.getSearchTerm();
        Pageable pageable = null;
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (0 < request.getLimit()) {
            pageable = Pagination.setPagination(request.getSkip(), request.getLimit(), Constants.UPDATED_AT,
                    Constants.BOOLEAN_FALSE);
        }
        Page<Village> villages = villageRepository.getVillagesByCountry(request.getCountryId(), pageable);
        if (!Objects.isNull(villages) && !villages.isEmpty()) {
            response.setData(new ModelMapper().map(villages.stream().toList(), new TypeToken<List<RegionDataDTO>>() {
            }.getType()));
            response.setTotalCount(villages.getTotalElements());
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public List<ApiRolePermission> getApiRolePermissionsByServiceName(String serviceName) {
        return apiRolePermissionRepository.findByServiceName(serviceName);
    }

}

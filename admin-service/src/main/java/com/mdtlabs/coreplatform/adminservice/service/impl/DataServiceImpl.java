package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.repository.ApiRolePermissionRepository;

import org.apache.commons.lang3.StringUtils;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Order;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Culture;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CultureRespository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityTypeRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.DataService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * <p>
 * This service class contain all the business logic for DataService
 * </p>
 *
 * @author Karthick Murugesan created on Feb 01, 2024
 */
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

    @Autowired
    private HealthFacilityTypeRepository healthFacilityTypeRepository;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CultureRespository cultureRespository;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillages(DataRequestDTO request) {
        List<Village> villages = villageRepository.getVillages(request.getCountryId(), request.getDistrictId(), request.getChiefdomId(), request.getSearchTerm());
        List<VillageDTO> villageResponse = new ArrayList<>();
        if (!Objects.isNull(villages) && !villages.isEmpty()) {
            villageResponse = mapper.map(villages, new TypeToken<List<VillageDTO>>() {
            }.getType());
        }
        return villageResponse;
    }

    /**
     * {@inheritDoc}
     */
    public List<ChiefdomDTO> getChiefDoms(DataRequestDTO request) {
        List<Chiefdom> chiefdoms = chiefdomRepository.findByCountryIdAndDistrictIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId(), request.getDistrictId());
        List<ChiefdomDTO> chiefdomResponse = new ArrayList<>();
        if (!Objects.isNull(chiefdoms) && !chiefdoms.isEmpty()) {
            chiefdomResponse = mapper.map(chiefdoms, new TypeToken<List<ChiefdomDTO>>() {
            }.getType());
        }
        return chiefdomResponse;
    }

    /**
     * {@inheritDoc}
     */
    public List<DistrictDTO> getDistricts(DataRequestDTO request) {
        List<District> districts = districtRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId());
        List<DistrictDTO> districtResponse = new ArrayList<>();
        if (!Objects.isNull(districts) && !districts.isEmpty()) {
            districtResponse = mapper.map(districts, new TypeToken<List<DistrictDTO>>() {
            }.getType());
        }
        return districtResponse;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<Map<String, Object>> getRegionDetails(SearchRequestDTO request) {
        ResponseListDTO<Map<String, Object>> response = new ResponseListDTO<>();
        String searchTerm = request.getSearchTerm();
        Pageable pageable = null;
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (0 < request.getLimit()) {
            List<Order> orders = List.of(Order.by("districtName"), Order.by("chiefdomName"), Order.by("villageName"));
            pageable = Pagination.setPagination(request.getSkip(), request.getLimit(), orders);
        }
        Page<Map<String, Object>> villages = villageRepository.getRegionDetailsByCountry(request.getCountryId(), searchTerm, pageable);

        response.setData((!StringUtils.isEmpty(searchTerm) && villages.isEmpty()) ? null : villages.toList());
        response.setTotalCount(villages.getTotalElements());
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public List<ApiRolePermission> getApiRolePermissionsByServiceName(String serviceName) {
        return apiRolePermissionRepository.findByServiceNameAndIsActiveTrueAndIsDeletedFalse(serviceName);
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityTypes> getHealthFacilityTypes() {
        return healthFacilityTypeRepository.findAllByIsActiveTrueAndIsDeletedFalse();
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillagesByIds(List<Long> ids) {
        List<Map<String, Object>> villages = villageRepository.getVillagesByIds(ids);
        List<VillageDTO> villageDTOs = new ModelMapper().map(villages, new TypeToken<List<VillageDTO>>() {
        }.getType());
        return villageDTOs;
    }

    /**
     * {@inheritDoc}
     */
    public List<String> getCountriesPhoneCodes() {
        List<Country> countries = countryRepository.findByIsDeletedFalseAndIsActiveTrue();
        return countries.stream().map(Country::getPhoneNumberCode).toList();
    }

    /**
     * {@inheritDoc}
     */
    public List<Culture> getCultures() {
        return cultureRespository.findAllByIsActiveTrueAndIsDeletedFalse();
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getUnlinkedVillages(DataRequestDTO request) {
        List<Village> villages = villageRepository.getUnlinkedVillages(request.getCountryId(), request.getDistrictId(),
                request.getChiefdomId(), request.getHealthFacilityId(), request.getSearchTerm());
        List<VillageDTO> villageResponse = new ArrayList<>();
        if (!Objects.isNull(villages) && !villages.isEmpty()) {
            villageResponse = mapper.map(villages, new TypeToken<List<VillageDTO>>() {}.getType());
        }
        return villageResponse;
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillagesWithoutUsers(SearchRequestDTO requestDto) {
        List<Map<String, Object>> villages = villageRepository.findUnlinkedVillagesByUserId(requestDto.getTenantIds(), requestDto.getUserId());
        List<VillageDTO> villageResponse = new ArrayList<>();
        if (!Objects.isNull(villages) && !villages.isEmpty()) {
            villageResponse = mapper.map(villages, new TypeToken<List<VillageDTO>>() {}.getType());
        }
        return villageResponse;
    }
}

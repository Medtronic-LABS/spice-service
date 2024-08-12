package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.adminservice.model.dto.CommonResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountryListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyDTO;
import com.mdtlabs.coreplatform.adminservice.repository.CommunityUnitRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountyRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.CountyService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.service.SubCountyService;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CommunityUnit;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;
import com.mdtlabs.coreplatform.commonservice.common.repository.ApiRolePermissionRepository;

import org.apache.commons.lang3.StringUtils;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Order;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CultureRespository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityTypeRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.DataService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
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

    private final CountyRepository countyRepository;
    private final SubCountyRepository subCountyRepository;
    private final VillageRepository villageRepository;
    private final ApiRolePermissionRepository apiRolePermissionRepository;
    private final HealthFacilityTypeRepository healthFacilityTypeRepository;
    private final CountryRepository countryRepository;
    private final CultureRespository cultureRespository;
    private final CountryService countryService;
    private final HealthFacilityService healthFacilityService;
    private final SubCountyService subCountyService;
    private final CountyService countyService;
    private final CommunityUnitRepository communityUnitRepository;

    private ModelMapper mapper = new ModelMapper();

    @Autowired
    public DataServiceImpl(CountryService countryService, SubCountyService subCountyService, HealthFacilityService healthFacilityService,
                           CountyService countyService, CountyRepository countyRepository, VillageRepository villageRepository,
                           ApiRolePermissionRepository apiRolePermissionRepository, HealthFacilityTypeRepository healthFacilityTypeRepository,
                           CountryRepository countryRepository, CultureRespository cultureRespository, SubCountyRepository subCountyRepository,
                           CommunityUnitRepository communityUnitRepository) {
        this.countyService = countyService;
        this.subCountyService = subCountyService;
        this.countryService = countryService;
        this.healthFacilityService = healthFacilityService;
        this.countryRepository = countryRepository;
        this.subCountyRepository = subCountyRepository;
        this.countyRepository = countyRepository;
        this.cultureRespository = cultureRespository;
        this.healthFacilityTypeRepository = healthFacilityTypeRepository;
        this.villageRepository = villageRepository;
        this.apiRolePermissionRepository = apiRolePermissionRepository;
        this.communityUnitRepository = communityUnitRepository;
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillages(DataRequestDTO request) {
        List<Village> villages = villageRepository.getVillages(request.getCountryId(), request.getCountyId(), request.getSubCountyId(), request.getSearchTerm());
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
        List<Chiefdom> chiefdoms = chiefdomRepository.findByCountryIdAndDistrictIdAndIsDeletedFalse(request.getCountryId(), request.getDistrictId());
        List<ChiefdomDTO> chiefdomResponse = new ArrayList<>();
        if (!Objects.isNull(chiefdoms) && !chiefdoms.isEmpty()) {
            chiefdomResponse = mapper.map(chiefdoms, new TypeToken<List<ChiefdomDTO>>() {
            }.getType());
        }
        return subCountyResponse;
    }

    /**
     * {@inheritDoc}
     */
    public List<DistrictDTO> getDistricts(DataRequestDTO request) {
        List<District> districts = districtRepository.findByCountryIdAndIsDeletedFalse(request.getCountryId());
        List<DistrictDTO> districtResponse = new ArrayList<>();
        if (!Objects.isNull(districts) && !districts.isEmpty()) {
            districtResponse = mapper.map(districts, new TypeToken<List<DistrictDTO>>() {
            }.getType());
        }
        return countyResponse;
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
            List<Order> orders = List.of(Order.by("countyName"), Order.by("subCountyName"), Order.by("villageName"));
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
        return apiRolePermissionRepository.findByServiceName(serviceName);
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityTypes> getHealthFacilityTypes() {
        return healthFacilityTypeRepository.findAll();
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillagesByIds(List<Long> ids) {
        List<Map<String, Object>> villages = villageRepository.getVillagesByIds(ids);
        return new ModelMapper().map(villages, new TypeToken<List<VillageDTO>>() {}.getType());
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
        return cultureRespository.findAll();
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

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<CountryListDTO> getCountryList(SearchRequestDTO requestDto) {
        String searchTerm = requestDto.getSearchTerm();
        Long totalCount = Constants.LONG_ZERO;
        List<CountryListDTO> countryListDTOs = new ArrayList<>();

        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            return new ResponseListDTO<>(countryListDTOs, totalCount);
        }
        Pageable pageable = Pagination.setPagination(requestDto.getSkip(), requestDto.getLimit(), Constants.CREATED_AT,
                Constants.BOOLEAN_FALSE);
        Page<Country> countries = countryService.getCountries(searchTerm, pageable);

        if (Constants.ZERO == requestDto.getSkip()) {
            totalCount = countries.getTotalElements();
        }
        constructCountryListResponse(countries.stream().toList(), countryListDTOs);
        return new ResponseListDTO<>(countryListDTOs, totalCount);
    }

    /**
     * <p>
     * Constructs country list response consists the count of county, sub county and health facility.
     * </p>
     *
     * @param countries       - The list of country entities retrieved is given
     * @param countryListDTOs - The country list details to be constructed is given
     */
    private void constructCountryListResponse(List<Country> countries, List<CountryListDTO> countryListDTOs) {
        if (!countries.isEmpty()) {
            List<Map<String, Object>> healthFacilityCount = healthFacilityService.getHealthFacilityCountByCountryIds(
                    countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE);
            List<Map<String, Object>> subCountyCount = subCountyService.getSubCountyCountByCountryIds(
                    countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE);
            List<Map<String, Object>> countyCount = countyService.getCountyCountByCountryIds(
                    countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE);
            for (Country country : countries) {
                CountryListDTO countryListDTO = new CountryListDTO();
                countryListDTO.setId(country.getId());
                countryListDTO.setName(country.getName());
                countryListDTO.setTenantId(country.getTenantId());
                countyCount.forEach(county -> {
                    if (country.getId() == county.get(Constants.COUNTRY_ID)) {
                        countryListDTO.setCountyCount(((Long) county.get(Constants.COUNT)).intValue());
                    }
                });
                subCountyCount.forEach(sc -> {
                    if (country.getId() == sc.get(Constants.COUNTRY_ID)) {
                        countryListDTO.setSubCountyCount(((Long) sc.get(Constants.COUNT)).intValue());
                    }
                });
                healthFacilityCount.forEach(hf -> {
                    if (country.getId() == hf.get(Constants.COUNTRY_ID)) {
                        countryListDTO.setHealthFacilityCount(((Long) hf.get(Constants.COUNT)).intValue());
                    }
                });
                countryListDTOs.add(countryListDTO);
            }
        }
    }

    public ResponseListDTO<CommonResponseDTO> getCommunityUnits(SearchRequestDTO requestDTO) {
        ResponseListDTO<CommonResponseDTO> response = new ResponseListDTO<>();
        String searchTerm = requestDTO.getSearchTerm();
        Pageable pageable = null;
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }

        if (0 < requestDTO.getLimit()) {
            pageable = Pagination.setPagination(requestDTO.getSkip(), requestDTO.getLimit(),
                    Constants.NAME, Constants.BOOLEAN_FALSE);
        }
        Page<CommunityUnit> communityUnits = communityUnitRepository.getCommunityUnits(requestDTO.getCountryId(),
                requestDTO.getParentRegionId(), searchTerm, pageable);
        response.setData((!StringUtils.isEmpty(searchTerm) && communityUnits.isEmpty()) ? null
                : mapper.map(communityUnits.stream().toList(), new TypeToken<List<CommonResponseDTO>>() {}.getType()));
        response.setTotalCount(communityUnits.getTotalElements());
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public List<SubCountyDTO> getSubCountiesByCountryId(Long countryId) {
        List<SubCounty> subCounties = subCountyRepository.findByCountryIdAndIsDeletedFalse(countryId);
        List<SubCountyDTO> subCountyResponse = new ArrayList<>();
        if (!Objects.isNull(subCounties) && !subCounties.isEmpty()) {
            subCountyResponse = mapper.map(subCounties, new TypeToken<List<SubCountyDTO>>() {}.getType());
        }
        return subCountyResponse;
    }
}

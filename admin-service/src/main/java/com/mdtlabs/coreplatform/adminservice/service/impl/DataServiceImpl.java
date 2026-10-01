package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.adminservice.model.dto.CommonResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountryListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityTypesDTO;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.service.DistrictService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.service.ChiefdomService;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CommunityUnit;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.commonservice.common.repository.ApiRolePermissionRepository;

import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Order;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;
import software.amazon.awssdk.services.ssm.model.GetParameterResponse;

import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CommunityUnitRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CultureRespository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityTypeRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.DataService;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScope;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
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

    private final DistrictRepository districtRepository;
    private final ChiefdomRepository chiefdomRepository;
    private final VillageRepository villageRepository;
    private final ApiRolePermissionRepository apiRolePermissionRepository;
    private final HealthFacilityTypeRepository healthFacilityTypeRepository;
    private final CountryRepository countryRepository;
    private final CultureRespository cultureRespository;
    private final CountryService countryService;
    private final HealthFacilityService healthFacilityService;
    private final ChiefdomService chiefdomService;
    private final DistrictService districtService;
    private final CommunityUnitRepository communityUnitRepository;
    private final DivisionRepository divisionRepository;
    private final GeoScopeService geoScopeService;

    private final RestTemplate restTemplate;

    private final SsmClient ssmClient;

    @Value("${app.isCloud}")
    String isCloud;

    @Value("${app.mapApiKey}")
    String mapApiKey;

    @Value("${app.apiKeyPath}")
    String apiKeyPath;

    private ModelMapper mapper = new ModelMapper();

    @Autowired
    public DataServiceImpl(CountryService countryService, ChiefdomService chiefdomService, HealthFacilityService healthFacilityService,
                           DistrictService districtService, DistrictRepository districtRepository, VillageRepository villageRepository,
                           ApiRolePermissionRepository apiRolePermissionRepository, HealthFacilityTypeRepository healthFacilityTypeRepository,
                           CountryRepository countryRepository, CultureRespository cultureRespository, ChiefdomRepository chiefdomRepository,
                           CommunityUnitRepository communityUnitRepository, DivisionRepository divisionRepository,
                           GeoScopeService geoScopeService, RestTemplate restTemplate, SsmClient ssmClient) {
        this.districtService = districtService;
        this.chiefdomService = chiefdomService;
        this.countryService = countryService;
        this.healthFacilityService = healthFacilityService;
        this.countryRepository = countryRepository;
        this.chiefdomRepository = chiefdomRepository;
        this.districtRepository = districtRepository;
        this.cultureRespository = cultureRespository;
        this.healthFacilityTypeRepository = healthFacilityTypeRepository;
        this.villageRepository = villageRepository;
        this.apiRolePermissionRepository = apiRolePermissionRepository;
        this.communityUnitRepository = communityUnitRepository;
        this.divisionRepository = divisionRepository;
        this.geoScopeService = geoScopeService;
        this.restTemplate = restTemplate;
        this.ssmClient = ssmClient;
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillages(DataRequestDTO request) {
        List<Long> chiefdomIds = !Objects.isNull(request.getChiefdomId()) ? List.of(request.getChiefdomId())
                : request.getChiefdomIds();
        List<Village> villages = !Objects.isNull(chiefdomIds) && !chiefdomIds.isEmpty()
                ? villageRepository.getVillagesByChiefdomIds(request.getCountryId(), request.getDistrictId(),
                chiefdomIds, request.getSearchTerm())
                : villageRepository.getVillages(request.getCountryId(), request.getDistrictId(),
                null, null, request.getSearchTerm());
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
    public List<ChiefdomDTO> getChiefdoms(DataRequestDTO request) {
        List<Long> districtIds = !(Objects.isNull(request.getDistrictId())) ? List.of(request.getDistrictId()) : request.getDistrictIds();
        List<Chiefdom> chiefdoms = chiefdomRepository.findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(request.getCountryId(), districtIds);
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
     * Distinct non-null IDs, or empty list if none (for region-by-id lookups).
     */
    private static List<Long> distinctNonNullIds(List<Long> ids) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return List.of();
        }
        List<Long> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        return distinct.isEmpty() ? List.of() : distinct;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DistrictDTO> getDistrictsByIds(Long countryId, List<Long> districtIds) {
        List<Long> distinctIds = distinctNonNullIds(districtIds);
        if (Objects.isNull(countryId) || distinctIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<District> found = districtRepository.findAllById(new LinkedHashSet<>(distinctIds));
        List<District> filtered = found.stream()
                .filter(d -> !d.isDeleted() && d.isActive() && Objects.equals(countryId, d.getCountryId()))
                .toList();
        if (filtered.isEmpty()) {
            return new ArrayList<>();
        }
        return mapper.map(filtered, new TypeToken<List<DistrictDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ChiefdomDTO> getChiefdomsByIds(Long countryId, List<Long> chiefdomIds) {
        List<Long> distinctIds = distinctNonNullIds(chiefdomIds);
        if (Objects.isNull(countryId) || distinctIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Chiefdom> found = chiefdomRepository.findAllById(new LinkedHashSet<>(distinctIds));
        List<Chiefdom> filtered = found.stream()
                .filter(c -> !c.isDeleted() && c.isActive() && Objects.equals(countryId, c.getCountryId()))
                .toList();
        if (filtered.isEmpty()) {
            return new ArrayList<>();
        }
        return mapper.map(filtered, new TypeToken<List<ChiefdomDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ChiefdomDTO> getChiefdomsByDistrictIds(Long countryId, List<Long> districtIds) {
        List<Long> distinctIds = distinctNonNullIds(districtIds);
        if (Objects.isNull(countryId) || distinctIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Chiefdom> chiefdoms = chiefdomRepository
                .findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(countryId, distinctIds);
        if (chiefdoms.isEmpty()) {
            return new ArrayList<>();
        }
        return mapper.map(chiefdoms, new TypeToken<List<ChiefdomDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityTypesDTO> getHealthFacilityTypesByCountryId(Long countryId) {
        List<HealthFacilityTypes> healthFacilityTypes = healthFacilityTypeRepository.findByCountryIdAndIsActiveTrueAndIsDeletedFalse(countryId);
        return new ModelMapper().map(healthFacilityTypes, new TypeToken<List<HealthFacilityTypesDTO>>() {
        }.getType());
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
        GeoScope geoScope = geoScopeService.resolveForCurrentUser();
        if (geoScope.isGeoScoped() && geoScope.hasNoAccess()) {
            response.setTotalCount(0L);
            return response;
        }
        if (0 < request.getLimit()) {
            List<Order> orders = List.of(Order.by("districtName"), Order.by("chiefdomName"), Order.by("villageName"));
            pageable = Pagination.setPagination(request.getSkip(), request.getLimit(), orders);
        }
        RegionDetailsFilter filter = new RegionDetailsFilter(request);
        Page<Map<String, Object>> villages = getRegionDetailsPage(request.getCountryId(), searchTerm, filter,
                pageable, geoScope);

        response.setData((!StringUtils.isEmpty(searchTerm) && villages.isEmpty()) ? null : villages.toList());
        response.setTotalCount(villages.getTotalElements());
        return response;
    }

    private Page<Map<String, Object>> getRegionDetailsPage(Long countryId, String searchTerm,
            RegionDetailsFilter filter, Pageable pageable, GeoScope geoScope) {
        if (!geoScope.isGeoScoped()) {
            return villageRepository.getRegionDetailsByCountry(countryId, searchTerm,
                    filter.divisions.apply, filter.divisions.ids, filter.districts.apply, filter.districts.ids,
                    filter.chiefdoms.apply, filter.chiefdoms.ids, filter.villages.apply, filter.villages.ids,
                    pageable);
        }
        if (geoScope.getScopeType() == GeoScope.ScopeType.AREA_MANAGER) {
            return villageRepository.getRegionDetailsByCountryAndChiefdomIds(countryId, searchTerm,
                    geoScope.getChiefdomIds(),
                    filter.divisions.apply, filter.divisions.ids, filter.districts.apply, filter.districts.ids,
                    filter.chiefdoms.apply, filter.chiefdoms.ids, filter.villages.apply, filter.villages.ids,
                    pageable);
        }
        return villageRepository.getRegionDetailsByCountryAndDistrictIds(countryId, searchTerm,
                geoScope.getDistrictIds(),
                filter.divisions.apply, filter.divisions.ids, filter.districts.apply, filter.districts.ids,
                filter.chiefdoms.apply, filter.chiefdoms.ids, filter.villages.apply, filter.villages.ids,
                pageable);
    }

    /**
     * Optional ID filter for a region-details query. When no IDs are requested, {@code apply} is false and
     * {@code ids} holds a placeholder so the native {@code IN (...)} clause always binds a non-empty list.
     */
    private record IdFilter(boolean apply, List<Long> ids) {

        private static final List<Long> PLACEHOLDER = List.of(-1L);

        static IdFilter of(Collection<Long> requestedIds) {
            List<Long> ids = Objects.isNull(requestedIds) ? List.of()
                    : distinctNonNullIds(new ArrayList<>(requestedIds));
            return ids.isEmpty() ? new IdFilter(false, PLACEHOLDER) : new IdFilter(true, ids);
        }
    }

    /**
     * Division/district/chiefdom/village filters requested on the region-details endpoint.
     */
    private record RegionDetailsFilter(IdFilter divisions, IdFilter districts, IdFilter chiefdoms,
            IdFilter villages) {

        RegionDetailsFilter(SearchRequestDTO request) {
            this(IdFilter.of(request.getDivisionIds()), IdFilter.of(request.getDistrictIds()),
                    IdFilter.of(request.getChiefdomIds()), IdFilter.of(request.getVillageIds()));
        }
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
    public List<HealthFacilityTypesDTO> getHealthFacilityTypes() {
        List<HealthFacilityTypes> healthFacilityTypes = healthFacilityTypeRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        return new ModelMapper().map(healthFacilityTypes, new TypeToken<List<HealthFacilityTypesDTO>>() {}.getType());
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
            villageResponse = mapper.map(villages, new TypeToken<List<VillageDTO>>() {
            }.getType());
        }
        return villageResponse;
    }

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
     * Constructs country list response consists the count of district, chiefdom and health facility.
     * </p>
     *
     * @param countries       - The list of country entities retrieved is given
     * @param countryListDTOs - The country list details to be constructed is given
     */
    private void constructCountryListResponse(List<Country> countries, List<CountryListDTO> countryListDTOs) {
        if (!countries.isEmpty()) {
            List<Map<String, Object>> healthFacilityCount = healthFacilityService.getHealthFacilityCountByCountryIds(
                    countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE);
            List<Map<String, Object>> chiefdomCount = chiefdomService.getChiefdomCountByCountryIds(
                    countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE);
            List<Map<String, Object>> districtCount = districtService.getDistrictCountByCountryIds(
                    countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE);
            for (Country country : countries) {
                CountryListDTO countryListDTO = new CountryListDTO();
                countryListDTO.setId(country.getId());
                countryListDTO.setName(country.getName());
                countryListDTO.setTenantId(country.getTenantId());
                countryListDTO.setAppTypes(country.getAppTypes());
                countryListDTO.setDisplayValues(country.getDisplayValues());
                districtCount.forEach(district -> {
                    Long countryId = (Long) district.get(Constants.COUNTRY_ID);
                    if (country.getId().equals(countryId)) {
                        countryListDTO.setDistrictCount(((Long) district.get(Constants.COUNT)).intValue());
                    }
                });
                chiefdomCount.forEach(sc -> {
                    Long countryId = (Long) sc.get(Constants.COUNTRY_ID);
                    if (country.getId().equals(countryId)) {
                        countryListDTO.setChiefdomCount(((Long) sc.get(Constants.COUNT)).intValue());
                    }
                });
                healthFacilityCount.forEach(hf -> {
                    Long countryId = (Long) hf.get(Constants.COUNTRY_ID);
                    if (country.getId().equals(countryId) ) {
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
    public List<ChiefdomDTO> getChiefdomsByCountryId(Long countryId) {
        List<Chiefdom> chiefdoms = chiefdomRepository.findByCountryIdAndIsDeletedFalse(countryId);
        List<ChiefdomDTO> chiefdomResponse = new ArrayList<>();
        if (!Objects.isNull(chiefdoms) && !chiefdoms.isEmpty()) {
            chiefdomResponse = mapper.map(chiefdoms, new TypeToken<List<ChiefdomDTO>>() {}.getType());
        }
        return chiefdomResponse;
    }

    @Override
    public List<VillageDTO> getVillagesByCountryId(Long countryId) {
        List<VillageDTO> villageDTOList = new ModelMapper().map(villageRepository.findByCountryIdAndIsDeletedFalse(countryId), new TypeToken<List<VillageDTO>>() {
        }.getType());
        List<VillageDTO> otherVillageDTO = new ModelMapper().map(villageRepository.getOther(Constants.OTHER_VIILAGE), new TypeToken<List<VillageDTO>>() {
        }.getType());
        villageDTOList.addAll(otherVillageDTO);
        return villageDTOList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Map<String, String>> getCitiesList(SearchRequestDTO requestDto) {
        HttpHeaders headers = new HttpHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);
        List<Map<String, String>> citiesList = new ArrayList<>();
        String apiKey = Boolean.parseBoolean(isCloud) ? getApiKey(apiKeyPath) : mapApiKey;
        String url = Constants.HERE_MAP_AUTOCOMPLETE_URL + apiKey + Constants.QUERY + requestDto.getSearchTerm()
                + Constants.TYPES_QUERY_PARAM;
        ResponseEntity<String> responseValue = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        if (HttpStatus.OK.equals(responseValue.getStatusCode())) {
            JSONObject response = new JSONObject(responseValue.getBody());
            if (response.has(Constants.ITEMS)) {
                JSONArray cities = response.getJSONArray(Constants.ITEMS);
                for (int index = 0; index < cities.length(); index++) {
                    JSONObject locationObj = cities.getJSONObject(index);
                    if (Objects.nonNull(locationObj.getString(Constants.RESULT_TYPE))
                            && locationObj.getString(Constants.RESULT_TYPE).equals(Constants.LOCALITY)) {
                        Map<String, String> city = new HashMap<>();
                        city.put(Constants.NAME, locationObj.getJSONObject(Constants.CITY_ADDRESS).getString(Constants.LABEL));
                        city.put(Constants.VALUE, locationObj.getString(Constants.ID));
                        citiesList.add(city);
                    }
                }
            }
        }
        return citiesList;
    }

    /**
     * <p>
     * This method is used to get API key from AWS.
     * </p>
     *
     * @param path                {@link String} Specifies the key path
     * @return the api key is returned
     */
    public String getApiKey(String path) {
        String apiKey = Constants.EMPTY;
        try {
            GetParameterRequest parameterRequest = GetParameterRequest.builder()
                    .name(path)
                    .withDecryption(Boolean.TRUE)
                    .build();
            GetParameterResponse parameterResponse = ssmClient.getParameter(parameterRequest);
            apiKey = parameterResponse.parameter().value();
        } catch (Exception e) {
            Logger.logError("Error while getting param store value using API key : " + e.getMessage());
            throw new BadRequestException(1006);
        }
        return apiKey;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Country getCountryById(Long countryId) {
        if (Objects.isNull(countryId)) {
            throw new BadRequestException(1001);
        }
        return countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Division> getDivisionsByCountryId(Long countryId) {
        if (Objects.isNull(countryId)) {
            throw new BadRequestException(1001);
        }
        return divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(countryId);
    }
}

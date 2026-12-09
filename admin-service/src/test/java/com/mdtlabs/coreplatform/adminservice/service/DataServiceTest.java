package com.mdtlabs.coreplatform.adminservice.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityTypesDTO;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.model.dto.CommonResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountryListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CultureRespository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CommunityUnitRepository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityTypeRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.service.impl.DataServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.CommunityUnit;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.repository.ApiRolePermissionRepository;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataServiceTest {

    @InjectMocks
    private DataServiceImpl dataService;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    ApiRolePermissionRepository apiRolePermissionRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    CultureRespository cultureRespository;

    @Mock
    private HealthFacilityTypeRepository healthFacilityTypeRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private DivisionRepository divisionRepository;

    @Mock
    private ChiefdomService chiefdomService;

    @Mock
    private CountryService countryService;

    @Mock
    private HealthFacilityService healthFacilityService;

    @Mock
    private DistrictService districtService;

    @Mock
    private CommunityUnitRepository communityUnitRepository;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private ModelMapper modelMapper;

    @Test
    void getVillages() {
        DataRequestDTO request = new DataRequestDTO();
        List<Village> villages = null;
        List<Long> chiefdomIds = List.of(1L);

        request.setChiefdomId(1l);
        request.setCountryId(1l);
        request.setDistrictId(1l);

        when(villageRepository.getVillagesByChiefdomIds(request.getCountryId(), request.getDistrictId(), chiefdomIds, request.getSearchTerm())).thenReturn(villages);
        List<VillageDTO> response = dataService.getVillages(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        villages = new ArrayList<>();
        when(villageRepository.getVillagesByChiefdomIds(request.getCountryId(), request.getDistrictId(), chiefdomIds, request.getSearchTerm())).thenReturn(villages);
        response = dataService.getVillages(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        villages = List.of(TestDataProvider.getVillage());
        when(villageRepository.getVillagesByChiefdomIds(request.getCountryId(), request.getDistrictId(), chiefdomIds, request.getSearchTerm())).thenReturn(villages);
        response = dataService.getVillages(request);
        assertNotNull(response);

        request.setChiefdomId(null);
        request.setChiefdomIds(chiefdomIds);
        when(villageRepository.getVillagesByChiefdomIds(request.getCountryId(), request.getDistrictId(), request.getChiefdomIds(), request.getSearchTerm())).thenReturn(villages);
        response = dataService.getVillages(request);
        assertNotNull(response);
    }

    @Test
    void getChiefdoms() {
        DataRequestDTO request = new DataRequestDTO();
        List<Chiefdom> chiefdoms = null;

        request.setChiefdomId(1l);
        request.setCountryId(1l);
        request.setDistrictId(1l);

        when(chiefdomRepository.findByCountryIdAndDistrictIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId(), request.getDistrictId())).thenReturn(chiefdoms);
        List<ChiefdomDTO> response = dataService.getChiefdoms(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        chiefdoms = new ArrayList<>();
        when(chiefdomRepository.findByCountryIdAndDistrictIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId(), request.getDistrictId())).thenReturn(chiefdoms);
        response = dataService.getChiefdoms(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        chiefdoms = List.of(TestDataProvider.getChiefdom());
        when(chiefdomRepository.findByCountryIdAndDistrictIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId(), request.getDistrictId())).thenReturn(chiefdoms);
        response = dataService.getChiefdoms(request);
        assertNotNull(response);
    }

    @Test
    void getDistricts() {
        DataRequestDTO request = new DataRequestDTO();
        List<District> districts = null;

        request.setChiefdomId(1l);
        request.setCountryId(1l);
        request.setDistrictId(1l);

        when(districtRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId())).thenReturn(districts);
        List<DistrictDTO> response = dataService.getDistricts(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        districts = new ArrayList<>();
        when(districtRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId())).thenReturn(districts);
        response = dataService.getDistricts(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        districts = List.of(TestDataProvider.getDistrict());
        when(districtRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(request.getCountryId())).thenReturn(districts);
        response = dataService.getDistricts(request);
        assertNotNull(response);
    }

    @Test
    void getDistrictsByIds() {
        District district = TestDataProvider.getDistrict();
        district.setCountryId(1L);
        when(districtRepository.findAllById(any())).thenReturn(List.of(district));
        List<DistrictDTO> result = dataService.getDistrictsByIds(1L, List.of(1L));
        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void getDistrictsByIdsReturnsEmptyWhenNoInput() {
        Assertions.assertTrue(dataService.getDistrictsByIds(null, List.of(1L)).isEmpty());
        Assertions.assertTrue(dataService.getDistrictsByIds(1L, null).isEmpty());
        Assertions.assertTrue(dataService.getDistrictsByIds(1L, List.of()).isEmpty());
    }

    @Test
    void getChiefdomsByIds() {
        Chiefdom chiefdom = TestDataProvider.getChiefdom();
        chiefdom.setCountryId(1L);
        chiefdom.setDistrictId(1L);
        when(chiefdomRepository.findAllById(any())).thenReturn(List.of(chiefdom));
        List<ChiefdomDTO> result = dataService.getChiefdomsByIds(1L, List.of(1L));
        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void getChiefdomsByIdsReturnsEmptyWhenNoInput() {
        Assertions.assertTrue(dataService.getChiefdomsByIds(null, List.of(1L)).isEmpty());
        Assertions.assertTrue(dataService.getChiefdomsByIds(1L, null).isEmpty());
        Assertions.assertTrue(dataService.getChiefdomsByIds(1L, List.of()).isEmpty());
    }

    @Test
    void getChiefdomsByDistrictIds() {
        Chiefdom chiefdom = TestDataProvider.getChiefdom();
        chiefdom.setCountryId(1L);
        chiefdom.setDistrictId(1L);
        when(chiefdomRepository.findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(1L, List.of(1L)))
                .thenReturn(List.of(chiefdom));
        List<ChiefdomDTO> result = dataService.getChiefdomsByDistrictIds(1L, List.of(1L));
        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void getChiefdomsByDistrictIdsReturnsEmptyWhenNoInput() {
        Assertions.assertTrue(dataService.getChiefdomsByDistrictIds(null, List.of(1L)).isEmpty());
        Assertions.assertTrue(dataService.getChiefdomsByDistrictIds(1L, null).isEmpty());
        Assertions.assertTrue(dataService.getChiefdomsByDistrictIds(1L, List.of()).isEmpty());
    }

    @Test
    void getChiefdomsByDistrictIdsReturnsEmptyWhenRepositoryReturnsEmpty() {
        when(chiefdomRepository.findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(1L, List.of(1L)))
                .thenReturn(new ArrayList<>());
        Assertions.assertTrue(dataService.getChiefdomsByDistrictIds(1L, List.of(1L)).isEmpty());
    }

    @Test
    void getRegionDetails() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm("abc");
        requestDTO.setLimit(10);
        requestDTO.setUserBased(true);
        List<Order> orders = List.of(Order.by("districtName"), Order.by("chiefdomName"), Order.by("villageName"));
        Pageable pageable = Pagination.setPagination(0, 10, orders);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        List<Map<String, Object>> regionDetails = List.of(new HashMap<>());
        Page<Map<String, Object>> regionDetailsPage = new PageImpl<>(regionDetails);
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.unrestricted());
        when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(false);
        ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(requestDTO);
        assertNotNull(response);
        requestDTO.setSearchTerm("ab");
        when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);

        when(villageRepository.getRegionDetailsByCountry(requestDTO.getCountryId(), requestDTO.getSearchTerm(), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), pageable)).thenReturn(regionDetailsPage);
        response = dataService.getRegionDetails(requestDTO);
        assertNotNull(response);

        pageable = null;
        requestDTO.setLimit(0);
        when(villageRepository.getRegionDetailsByCountry(requestDTO.getCountryId(), requestDTO.getSearchTerm(), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), pageable)).thenReturn(regionDetailsPage);
        response = dataService.getRegionDetails(requestDTO);
        assertNotNull(response);

        TestDataProvider.cleanUp();
    }

    @Test
    void getRegionDetails_returnsEmptyWhenGeoScopedUserHasNoAssignments() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            requestDTO.setSearchTerm("ab");
            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.chiefdomScoped(List.of(), List.of()));

            ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(requestDTO);

            assertEquals(0L, response.getTotalCount());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getRegionDetails_filtersByChiefdomIdsForAreaManager() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            requestDTO.setSearchTerm("ab");
            requestDTO.setLimit(10);
            Pageable pageable = Pagination.setPagination(0, 10,
                    List.of(Order.by("districtName"), Order.by("chiefdomName"), Order.by("villageName")));
            Page<Map<String, Object>> regionDetailsPage = new PageImpl<>(List.of(new HashMap<>()));

            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.chiefdomScoped(List.of(10L), List.of(100L)));
            when(villageRepository.getRegionDetailsByCountryAndChiefdomIds(
                    requestDTO.getCountryId(), requestDTO.getSearchTerm(), List.of(10L), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), pageable))
                    .thenReturn(regionDetailsPage);

            ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(requestDTO);

            assertNotNull(response);
            assertEquals(1L, response.getTotalCount());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getRegionDetails_filtersByDistrictIdsForDivisionalManager() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            requestDTO.setSearchTerm("ab");
            requestDTO.setLimit(10);
            Pageable pageable = Pagination.setPagination(0, 10,
                    List.of(Order.by("districtName"), Order.by("chiefdomName"), Order.by("villageName")));
            Page<Map<String, Object>> regionDetailsPage = new PageImpl<>(List.of(new HashMap<>()));

            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(100L, 200L)));
            when(villageRepository.getRegionDetailsByCountryAndDistrictIds(
                    requestDTO.getCountryId(), requestDTO.getSearchTerm(), List.of(100L, 200L), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), false, List.of(-1L), pageable))
                    .thenReturn(regionDetailsPage);

            ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(requestDTO);

            assertNotNull(response);
            assertEquals(1L, response.getTotalCount());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getRegionDetails_appliesRequestedRegionFilters() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            requestDTO.setSearchTerm("ab");
            requestDTO.setLimit(10);
            requestDTO.setDivisionIds(List.of(1L, 1L));
            requestDTO.setDistrictIds(List.of(2L));
            requestDTO.setChiefdomIds(new ArrayList<>());
            requestDTO.setVillageIds(Set.of(4L));
            Pageable pageable = Pagination.setPagination(0, 10,
                    List.of(Order.by("districtName"), Order.by("chiefdomName"), Order.by("villageName")));
            Page<Map<String, Object>> regionDetailsPage = new PageImpl<>(List.of(new HashMap<>()));

            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.unrestricted());
            when(villageRepository.getRegionDetailsByCountry(requestDTO.getCountryId(), requestDTO.getSearchTerm(),
                    true, List.of(1L), true, List.of(2L), false, List.of(-1L), true, List.of(4L), pageable))
                    .thenReturn(regionDetailsPage);

            ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(requestDTO);

            assertEquals(1L, response.getTotalCount());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getApiRolePermissionsByServiceName() {
        //given
        List<ApiRolePermission> apiRolePermissions = new ArrayList<>();
        //when
        when(apiRolePermissionRepository.findByServiceNameAndIsActiveTrueAndIsDeletedFalse(TestConstants.FIRST_NAME)).thenReturn(apiRolePermissions);

        //then
        List<ApiRolePermission> response = dataService.getApiRolePermissionsByServiceName(TestConstants.FIRST_NAME);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilityTypes() {
        List<HealthFacilityTypes> healthFacilityTypes = new ArrayList<>();
        when(healthFacilityTypeRepository.findAll()).thenReturn(healthFacilityTypes);

        List<HealthFacilityTypesDTO> response = dataService.getHealthFacilityTypes();
        assertNotNull(response);
    }

    @Test
    void getVillagesByIds() {
        List<Long> ids = List.of(1l);
        List<Map<String, Object>> villages = List.of(new HashMap<>());

        when(villageRepository.getVillagesByIds(ids)).thenReturn(villages);
        List<VillageDTO> response = dataService.getVillagesByIds(ids);
        assertNotNull(response);
    }

    @Test
    void getVillagesByIds_villageWithNoHealthFacilityLink_stillReturned() {
        // Regression for UHIS-1885: GET_VILLAGES_BY_IDS used to INNER JOIN health_facility_village,
        // which silently dropped a village with no facility link (e.g. a freshly onboarded
        // district) from the result entirely. A row lacking a healthFacilityId key must still
        // come back as a VillageDTO with its district/chiefdom populated.
        List<Long> ids = List.of(765L);
        Map<String, Object> unlinkedVillageRow = new HashMap<>();
        unlinkedVillageRow.put("id", 765L);
        unlinkedVillageRow.put("name", "DIOR");
        unlinkedVillageRow.put("districtId", 8L);
        unlinkedVillageRow.put("chiefdomId", 49L);
        List<Map<String, Object>> villages = List.of(unlinkedVillageRow);

        when(villageRepository.getVillagesByIds(ids)).thenReturn(villages);
        List<VillageDTO> response = dataService.getVillagesByIds(ids);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(765L, response.get(0).getId());
        assertNull(response.get(0).getHealthFacilityId());
    }

    @Test
    void getVillagesByIds_villageWithHealthFacilityLink_healthFacilityIdStillPopulated() {
        // The LEFT JOIN fix must not regress the existing case: a village that IS linked to a
        // health facility still needs healthFacilityId populated for /admin-service/villages-by-ids
        // callers outside this codebase (the endpoint is reachable directly via nginx, not just
        // through the internal Feign client).
        List<Long> ids = List.of(26L);
        Map<String, Object> linkedVillageRow = new HashMap<>();
        linkedVillageRow.put("id", 26L);
        linkedVillageRow.put("name", "BARABARI");
        linkedVillageRow.put("districtId", 1L);
        linkedVillageRow.put("chiefdomId", 1L);
        linkedVillageRow.put("healthFacilityId", 13L);
        List<Map<String, Object>> villages = List.of(linkedVillageRow);

        when(villageRepository.getVillagesByIds(ids)).thenReturn(villages);
        List<VillageDTO> response = dataService.getVillagesByIds(ids);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(13L, response.get(0).getHealthFacilityId());
    }


    @Test
    void getCountriesPhoneCodes() {
        //given
        List<Country> countries = List.of(TestDataProvider.getCountry());

        //when
        when(countryRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(countries);

        //then
        List<String> response = dataService.getCountriesPhoneCodes();
        assertNotNull(response);
    }

    @Test
    void getCultures() {
        //given
        List<Culture> cultures = List.of(TestDataProvider.getCulture());

        //when
        when(cultureRespository.findAll()).thenReturn(cultures);

        //then
        List<Culture> response = dataService.getCultures();
        assertNotNull(response);
    }

    @Test
    void getUnlinkedVillages() {
        DataRequestDTO request = new DataRequestDTO();
        List<Village> villages = null;

        request.setChiefdomId(1L);
        request.setCountryId(1L);
        request.setDistrictId(1L);
        request.setHealthFacilityId(1L);

        when(villageRepository.getUnlinkedVillages(request.getCountryId(), request.getDistrictId(), request.getChiefdomId(),
                request.getHealthFacilityId(), request.getSearchTerm())).thenReturn(villages);
        List<VillageDTO> response = dataService.getUnlinkedVillages(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response, new ArrayList<>());

        villages = new ArrayList<>();
        when(villageRepository.getUnlinkedVillages(request.getCountryId(), request.getDistrictId(), request.getChiefdomId(),
                request.getHealthFacilityId(), request.getSearchTerm())).thenReturn(villages);
        response = dataService.getVillages(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response, new ArrayList<>());

        villages = List.of(TestDataProvider.getVillage());
        when(villageRepository.getUnlinkedVillages(request.getCountryId(), request.getDistrictId(), request.getChiefdomId(),
                request.getHealthFacilityId(), request.getSearchTerm())).thenReturn(villages);
        response = dataService.getUnlinkedVillages(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(villages.size(), response.size());
    }

    @Test
    void getVillagesWithoutUsers() {
        SearchRequestDTO request = new SearchRequestDTO();
        List<Village> villages = null;
        List<Map<String, Object>> villageResponse = null;

        request.setUserId(1L);
        request.setTenantIds(List.of(1L));

        when(villageRepository.findUnlinkedVillagesByUserId(request.getTenantIds(), request.getUserId())).thenReturn(
                null);
        List<VillageDTO> response = dataService.getVillagesWithoutUsers(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response, new ArrayList<>());

        villageResponse = new ArrayList<>();
        when(villageRepository.findUnlinkedVillagesByUserId(request.getTenantIds(), request.getUserId())).thenReturn(villageResponse);
        response = dataService.getVillagesWithoutUsers(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(response, new ArrayList<>());

        Village village = new Village();
        village.setId(1l);
        village.setName("village 1");

        villages = List.of(TestDataProvider.getVillage());
        villageResponse.add(Map.of("name", "Village 1", "id",1L));
        when(villageRepository.findUnlinkedVillagesByUserId(request.getTenantIds(), request.getUserId())).thenReturn(villageResponse);
        response = dataService.getVillagesWithoutUsers(request);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(villages.size(), response.size());
    }

    @Test
    void testGetCountryList() {
        //given
        SearchRequestDTO requestDTO = TestDataProvider.getRequestDtoForPagination("a", Constants.ZERO,
                TestConstants.TEN);
        requestDTO.setTenantId(TestConstants.ONE);
        String formattedSearchTerm = "a".replaceAll(Constants.SEARCH_TERM, Constants.EMPTY);
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN, Sort.by(Constants.CREATED_AT).descending());
        Page<Country> countries = new PageImpl<>(TestDataProvider.getCountries());
        List<Map<String, Object>> sitesCount = List.of(Map.of(Constants.COUNTRY_ID, TestConstants.ONE,
                Constants.COUNT, TestConstants.ONE), Map.of(Constants.COUNTRY_ID, TestConstants.TWO,
                Constants.COUNT, TestConstants.ONE));
        List<Map<String, Object>> operatingUnitsCount = List.of(Map.of(Constants.COUNTRY_ID, TestConstants.ONE,
                Constants.COUNT, TestConstants.ONE), Map.of(Constants.COUNTRY_ID, TestConstants.TWO,
                Constants.COUNT, TestConstants.ONE));
        List<Map<String, Object>> accountsCount = List.of(Map.of(Constants.COUNTRY_ID, TestConstants.ONE,
                Constants.COUNT, TestConstants.ONE), Map.of(Constants.COUNTRY_ID, TestConstants.TWO,
                Constants.COUNT, TestConstants.ONE));
        List<CountryListDTO> countryListDTOs = TestDataProvider.getCountryListDTOs();
        List<Long> countryIds = List.of(TestConstants.ONE, TestConstants.TWO);

        //when
        when(countryService.getCountries(formattedSearchTerm, pageable)).thenReturn(countries);
        when(healthFacilityService.getHealthFacilityCountByCountryIds(
                countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE)).thenReturn(sitesCount);
        when(chiefdomService.getChiefdomCountByCountryIds(
                countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE)).thenReturn(operatingUnitsCount);
        when(districtService.getDistrictCountByCountryIds(
                countries.stream().map(BaseEntity::getId).toList(), Constants.BOOLEAN_TRUE)).thenReturn(accountsCount);

        //then
        ResponseListDTO<CountryListDTO> actualCountries = dataService.getCountryList(requestDTO);
        assertNotNull(actualCountries);
        assertFalse(Objects.isNull(actualCountries.getData()));
        assertFalse(Objects.isNull(actualCountries.getTotalCount()));
        assertEquals(countryListDTOs, actualCountries.getData());
        assertEquals(countryIds.size(), actualCountries.getTotalCount());
    }

    @Test
    void getEmptyCountryList() {
        //given
        SearchRequestDTO requestDTO = TestDataProvider.getRequestDtoForPagination("%", Constants.ZERO,
                TestConstants.TEN);

        //then
        ResponseListDTO<CountryListDTO> responseListDTO = dataService.getCountryList(requestDTO);
        assertNotNull(responseListDTO);
        assertEquals(Constants.LONG_ZERO, responseListDTO.getTotalCount());
    }

    @Test
    void getCommunityUnitsReturnsNonEmptyListForValidRequest() {
        SearchRequestDTO requestDTO = TestDataProvider.getRequestDtoForPagination(Constants.DATA, Constants.ZERO,
                TestConstants.TEN);
        Pageable pageable = Pagination.setPagination(requestDTO.getSkip(), requestDTO.getLimit(), Constants.NAME, Constants.BOOLEAN_FALSE);
        Page<CommunityUnit> communityUnitsPage = new PageImpl<>(List.of(TestDataProvider.getCommunityUnit()));

        //when
        when(communityUnitRepository.getCommunityUnits(requestDTO.getCountryId(), requestDTO.getParentRegionId(), requestDTO.getSearchTerm(), pageable))
                .thenReturn(communityUnitsPage);
        when(modelMapper.map(communityUnitsPage, new TypeToken<List<CommonResponseDTO>>() {
        }.getType())).thenReturn(List.of(new CommonResponseDTO()));

        //then
        ResponseListDTO<CommonResponseDTO> response = dataService.getCommunityUnits(requestDTO);
        assertNotNull(response);
        assertFalse(response.getData().isEmpty());
        assertEquals(Constants.LONG_ONE, response.getTotalCount());
    }

    @Test
    void getCommunityUnitsReturnsEmptyListForInvalidSearchTerm() {
        //given
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm("/");

        //then
        ResponseListDTO<CommonResponseDTO> response = dataService.getCommunityUnits(requestDTO);
        assertNotNull(response);
        assertEquals(Constants.LONG_ZERO, response.getTotalCount());
        assertNull(response.getData());
    }

    @Test
    void getCommunityUnitsHandlesPaginationCorrectly() {
        //given
        SearchRequestDTO requestDTO = TestDataProvider.getRequestDtoForPagination(Constants.DATA, Constants.ZERO,
                Constants.FOUR);
        Pageable pageable = Pagination.setPagination(requestDTO.getSkip(), requestDTO.getLimit(), Constants.NAME, Constants.BOOLEAN_FALSE);
        Page<CommunityUnit> communityUnitsPage = new PageImpl<>(List.of(TestDataProvider.getCommunityUnit(), TestDataProvider.getCommunityUnit()), pageable, 2);

        //when
        when(communityUnitRepository.getCommunityUnits(requestDTO.getCountryId(), requestDTO.getParentRegionId(),
                requestDTO.getSearchTerm(), pageable)).thenReturn(communityUnitsPage);
        when(modelMapper.map(communityUnitsPage, new TypeToken<List<CommonResponseDTO>>() {
        }.getType()))
                .thenReturn(List.of(TestDataProvider.getCommunityUnit(), TestDataProvider.getCommunityUnit()));

        //then
        ResponseListDTO<CommonResponseDTO> response = dataService.getCommunityUnits(requestDTO);
        assertNotNull(response);
        assertEquals(Constants.TWO, response.getData().size());
        assertEquals(Constants.TWO, response.getTotalCount());
    }

    @Test
    void getCommunityUnitsReturnsEmptyListWhenLimitIsZero() {
        //given
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm(TestConstants.ARGUMENT);
        requestDTO.setLimit(Constants.ZERO);
        Page<CommunityUnit> communityUnitsPage = new PageImpl<>(new ArrayList<>());

        //when
        when(communityUnitRepository.getCommunityUnits(requestDTO.getCountryId(), requestDTO.getParentRegionId(),
                requestDTO.getSearchTerm(), null)).thenReturn(communityUnitsPage);
        when(modelMapper.map(communityUnitsPage, new TypeToken<List<CommonResponseDTO>>() {
        }.getType()))
                .thenReturn(List.of(TestDataProvider.getCommunityUnit(), TestDataProvider.getCommunityUnit()));

        //then
        ResponseListDTO<CommonResponseDTO> response = dataService.getCommunityUnits(requestDTO);
        assertNotNull(response);
        assertEquals(Constants.LONG_ZERO, response.getTotalCount());
        assertNull(response.getData());
    }

    @Test
    void getChiefdomByCountryId() {
        //given
        List<Chiefdom> chiefdom = List.of(TestDataProvider.getChiefdom());

        //when
        when(chiefdomRepository.findByCountryIdAndIsDeletedFalse(TestConstants.ONE)).thenReturn(chiefdom);

        //then
        List<ChiefdomDTO> response = dataService.getChiefdomsByCountryId(TestConstants.ONE);
        Assertions.assertNotNull(response);

    }

    @Test
    void getVillagesByCountryId() {
        //when
        when(villageRepository.findByCountryIdAndIsDeletedFalse(TestConstants.ONE)).thenReturn(List.of());

        //then
        List<VillageDTO> response = dataService.getVillagesByCountryId(TestConstants.ONE);
        Assertions.assertNotNull(response);
    }

      @Test
    void getHealthFacilityTypesByCountryId() {
        Long countryId = 2L;
        HealthFacilityTypes type = new HealthFacilityTypes();
        type.setId(4L);
        type.setName("Community Clinic");
        type.setAppTypes(List.of("COMMUNITY"));
        type.setCountryId(countryId);

        when(healthFacilityTypeRepository.findByCountryIdAndIsActiveTrueAndIsDeletedFalse(countryId))
            .thenReturn(List.of(type));

        List<HealthFacilityTypesDTO> response = dataService.getHealthFacilityTypesByCountryId(countryId);
        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Community Clinic", response.getFirst().getName());
        assertEquals(4L, response.getFirst().getId());
    }

    @Test
    void getCountryByIdThrowsWhenCountryIdNull() {
        assertThrows(BadRequestException.class, () -> dataService.getCountryById(null));
    }

    @Test
    void getCountryByIdReturnsCountry() {
        //given
        Country country = TestDataProvider.getCountry();
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(TestConstants.ONE)).thenReturn(country);

        //when
        Country response = dataService.getCountryById(TestConstants.ONE);

        //then
        assertNotNull(response);
        assertEquals(country, response);
    }

    @Test
    void getDivisionsByCountryIdThrowsWhenCountryIdNull() {
        assertThrows(BadRequestException.class, () -> dataService.getDivisionsByCountryId(null));
    }

    @Test
    void getDivisionsByCountryIdReturnsList() {
        //given
        List<Division> divisions = List.of(new Division());
        when(divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(TestConstants.ONE)).thenReturn(divisions);

        //when
        List<Division> response = dataService.getDivisionsByCountryId(TestConstants.ONE);

        //then
        assertNotNull(response);
        assertEquals(divisions, response);
    }
}

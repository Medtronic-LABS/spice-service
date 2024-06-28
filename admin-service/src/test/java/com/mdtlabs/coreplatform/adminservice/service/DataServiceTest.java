package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Order;

import com.mdtlabs.coreplatform.adminservice.model.dto.CountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Culture;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityTypes;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CultureRespository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityTypeRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.DataServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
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
    private SubCountyRepository subCountyRepository;

    @Mock
    ApiRolePermissionRepository apiRolePermissionRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    CultureRespository cultureRespository;

    @Mock
    private HealthFacilityTypeRepository healthFacilityTypeRepository;

    @Mock
    CountryRepository countryRepository;

    @Test
    void getVillages() {
        DataRequestDTO request = new DataRequestDTO();
        List<Village> villages = null;

        request.setSubCountyId(1l);
        request.setCountryId(1l);
        request.setCountyId(1l);

        when(villageRepository.getVillages(request.getCountryId(), request.getCountyId(), request.getSubCountyId(), request.getSearchTerm())).thenReturn(villages);
        List<VillageDTO> response = dataService.getVillages(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        villages = new ArrayList<>();
        when(villageRepository.getVillages(request.getCountryId(), request.getCountyId(), request.getSubCountyId(), request.getSearchTerm())).thenReturn(villages);
        response = dataService.getVillages(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        villages = List.of(TestDataProvider.getVillage());
        when(villageRepository.getVillages(request.getCountryId(), request.getCountyId(), request.getSubCountyId(), request.getSearchTerm())).thenReturn(villages);
        response = dataService.getVillages(request);
        assertNotNull(response);
    }

    @Test
    void getSubCounties() {
        DataRequestDTO request = new DataRequestDTO();
        List<SubCounty> subCounties = null;

        request.setSubCountyId(1l);
        request.setCountryId(1l);
        request.setCountyId(1l);

        when(subCountyRepository.findByCountryIdAndCountyIdAndIsDeletedFalse(request.getCountryId(), request.getCountyId())).thenReturn(subCounties);
        List<SubCountyDTO> response = dataService.getSubCounties(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        subCounties = new ArrayList<>();
        when(subCountyRepository.findByCountryIdAndCountyIdAndIsDeletedFalse(request.getCountryId(), request.getCountyId())).thenReturn(subCounties);
        response = dataService.getSubCounties(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        subCounties = List.of(TestDataProvider.getSubCounty());
        when(subCountyRepository.findByCountryIdAndCountyIdAndIsDeletedFalse(request.getCountryId(), request.getCountyId())).thenReturn(subCounties);
        response = dataService.getSubCounties(request);
        assertNotNull(response);
    }

    @Test
    void getCounties() {
        DataRequestDTO request = new DataRequestDTO();
        List<County> counties = null;

        request.setSubCountyId(1l);
        request.setCountryId(1l);
        request.setCountyId(1l);

        when(countyRepository.findByCountryIdAndIsDeletedFalse(request.getCountryId())).thenReturn(counties);
        List<CountyDTO> response = dataService.getCounties(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        counties = new ArrayList<>();
        when(countyRepository.findByCountryIdAndIsDeletedFalse(request.getCountryId())).thenReturn(counties);
        response = dataService.getCounties(request);
        assertNotNull(response);
        assertEquals(response, new ArrayList<>());

        counties = List.of(TestDataProvider.getCounty());
        when(countyRepository.findByCountryIdAndIsDeletedFalse(request.getCountryId())).thenReturn(counties);
        response = dataService.getCounties(request);
        assertNotNull(response);
    }

    @Test
    void getRegionDetails() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm("abc");
        requestDTO.setLimit(10);
        requestDTO.setUserBased(true);
        List<Order> orders = List.of(Order.by("countyName"), Order.by("subCountyName"), Order.by("villageName"));
        Pageable pageable = Pagination.setPagination(0, 10, orders);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        List<Map<String, Object>> regionDetails = List.of(new HashMap<>());
        Page<Map<String, Object>> regionDetailsPage = new PageImpl<>(regionDetails);
        when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(false);
        ResponseListDTO<Map<String, Object>> response = dataService.getRegionDetails(requestDTO);
        assertNotNull(response);
        requestDTO.setSearchTerm("ab");
        when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);

        when(villageRepository.getRegionDetailsByCountry(requestDTO.getCountryId(), requestDTO.getSearchTerm(), pageable)).thenReturn(regionDetailsPage);
        response = dataService.getRegionDetails(requestDTO);
        assertNotNull(response);

        pageable = null;
        requestDTO.setLimit(0);
        when(villageRepository.getRegionDetailsByCountry(requestDTO.getCountryId(), requestDTO.getSearchTerm(), pageable)).thenReturn(regionDetailsPage);
        response = dataService.getRegionDetails(requestDTO);
        assertNotNull(response);

        TestDataProvider.cleanUp();
    }

    @Test
    void getApiRolePermissionsByServiceName() {
        //given
        List<ApiRolePermission> apiRolePermissions = new ArrayList<>();
        //when
        when(apiRolePermissionRepository.findByServiceName(TestConstants.FIRST_NAME)).thenReturn(apiRolePermissions);

        //then
        List<ApiRolePermission> response = dataService.getApiRolePermissionsByServiceName(TestConstants.FIRST_NAME);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilityTypes() {
        List<HealthFacilityTypes> healthFacilityTypes = new ArrayList<>();
        when(healthFacilityTypeRepository.findAll()).thenReturn(healthFacilityTypes);

        List<HealthFacilityTypes> response = dataService.getHealthFacilityTypes();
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

        villages = new ArrayList<>();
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
}

package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.model.dto.CountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyRequestDTO;
import com.mdtlabs.coreplatform.adminservice.service.CountyService;
import com.mdtlabs.coreplatform.adminservice.service.SubCountyService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountyRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityFilterDTO;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @InjectMocks
    AdminController adminController;

    @Mock
    private HealthFacilityService healthFacilityService;

    @Mock
    private CountyService countyService;

    @Mock
    private CountryService countryService;

    @Mock
    private SubCountyService subCountyService;

    @Mock
    private ModelMapper modelMapper;

    @Test
    void createCountry() {
        CountryRequestDTO request = new CountryRequestDTO();
        Country country = TestDataProvider.getCountry();

        when(countryService.createCountry(request)).thenReturn(country);

        Country response = adminController.createCountry(request);
        assertNotNull(response);
    }

    @Test
    void updateCountry() {
        CountryRequestDTO request = new CountryRequestDTO();
        Country country = TestDataProvider.getCountry();

        when(countryService.updateCountry(request)).thenReturn(country);

        SuccessResponse<Country> response = adminController.updateCountry(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());

    }

    @Test
    void getCountryById() {
        SearchRequestDTO request = new SearchRequestDTO();
        CountryDTO countryDTO = new CountryDTO();

        when(countryService.getCountryDetails(request)).thenReturn(countryDTO);

        SuccessResponse<CountryDTO> response = adminController.getCountryById(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void addRegionAdmin() {
        UserRequestDTO userRequest = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();

        when(countryService.addRegionAdmin(userRequest)).thenReturn(userResponse);
        SuccessResponse<UserResponseDTO> response = adminController.addRegionAdmin(userRequest);
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void updateRegionAdmin() {
        UserRequestDTO userRequest = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();

        when(countryService.updateRegionAdmin(userRequest)).thenReturn(userResponse);
        SuccessResponse<UserResponseDTO> response = adminController.updateRegionAdmin(userRequest);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void removeRegionAdmin() {
        SearchRequestDTO request = new SearchRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();

        when(countryService.removeAdmin(request)).thenReturn(userResponse);
        SuccessResponse<UserResponseDTO> response = adminController.removeRegionAdmin(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void addHealthFacility() {
        HealthFacilityRequestDTO request = new HealthFacilityRequestDTO();
        HealthFacility healthFacility = new HealthFacility();

        when(healthFacilityService.createHealthFacility(request)).thenReturn(healthFacility);

        HealthFacility response = adminController.addHealthFacility(request);
        assertNotNull(response);
    }

    @Test
    void updateHealthFacility() {
        HealthFacilityRequestDTO request = new HealthFacilityRequestDTO();
        HealthFacility healthFacility = new HealthFacility();

        when(healthFacilityService.updateHealthFacility(request)).thenReturn(healthFacility);

        SuccessResponse<HealthFacility> response = adminController.updateHealthFacility(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilityList() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<HealthFacilityDTO> healthFacility = new ResponseListDTO<>();

        when(healthFacilityService.getHealthFacilities(request)).thenReturn(healthFacility);

        SuccessResponse<HealthFacilityDTO> response = adminController.getHealthFacilityList(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilityListForCfrUser() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<HealthFacilityDTO> healthFacility = new ResponseListDTO<>();

        when(healthFacilityService.getHealthFacilities(request)).thenReturn(healthFacility);

        ResponseEntity<ResponseListDTO<HealthFacilityDTO>> response = adminController.getHealthFacilityListForCfr(request);
        assertNotNull(response);
        assertEquals(healthFacility, response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilityDetails() {
        SearchRequestDTO request = new SearchRequestDTO();
        HealthFacilityDTO healthFacility = new HealthFacilityDTO();

        when(healthFacilityService.getHealthFacilityDetails(request)).thenReturn(healthFacility);

        SuccessResponse<HealthFacilityDTO> response = adminController.getHealthFacilityDetails(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());

    }


    @Test
    void addHealthFacilityUser() {
        UserRequestDTO request = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();

        when(healthFacilityService.addHealthFacilityUser(request)).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.addHealthFacilityUser(request);
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        request.setTenantId(TestConstants.ONE);
        response = adminController.addHealthFacilityUser(request);
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void updateHealthfacilityAdmin() {
        UserRequestDTO request = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();

        when(healthFacilityService.updateHealthFacilityUser(request)).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.updateHealthfacilityAdmin(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void deleteHealthFacilityAdmin() {
        SearchRequestDTO request = new SearchRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();

        when(healthFacilityService.deleteHealthFacilityAdmin(request)).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.deleteHealthFacilityAdmin(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilitiesByCountry() {
        Long id = 1l;
        List<HealthFacilityDTO> healthFacilityDTOs = new ArrayList<>();

        when(healthFacilityService.getHealthFacilitiesByCountryId(id)).thenReturn(healthFacilityDTOs);

        List<HealthFacilityDTO> response = adminController.getHealthFacilitiesByCountry(id);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilitiesBySubCounty() {
        Long id = 1l;
        List<HealthFacilityDTO> healthFacilityDTOs = new ArrayList<>();

        when(healthFacilityService.getHealthFacilitiesBySubCountyId(id)).thenReturn(healthFacilityDTOs);

        List<HealthFacilityDTO> response = adminController.getHealthFacilitiesBySubCounty(id);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilitiesByTenants() {
        List<Long> ids = List.of(1l);
        List<HealthFacilityDTO> healthFacilityDTOs = new ArrayList<>();

        when(healthFacilityService.getHealthFacilitiesByTenants(ids)).thenReturn(healthFacilityDTOs);

        List<HealthFacilityDTO> response = adminController.getHealthFacilitiesByTenants(ids);
        assertNotNull(response);
    }

    @Test
    void getVillagesByTenants() {
        SearchRequestDTO request = new SearchRequestDTO();
        List<VillageDTO> villageDTOs = new ArrayList<>();

        when(healthFacilityService.getVillagesByFacility(request.getTenantIds())).thenReturn(villageDTOs);

        SuccessResponse<VillageDTO> response = adminController.getVillagesByTenants(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    @DisplayName("Should return all health facilities by county id when exist")
    void shouldReturnAllHealthFacilitiesByCountyIdWhenExist() {
        SearchRequestDTO requestDTO = new SearchRequestDTO();
        List<HealthFacilityDTO> mockFacilities = List.of(new HealthFacilityDTO());

        when(healthFacilityService.getAllHealthFacilitiesByCountyId(requestDTO)).thenReturn(mockFacilities);

        SuccessResponse<HealthFacilityDTO> response = adminController.getAllHealthFacilities(requestDTO);

        assertNotNull(response);
    }

    @Test
    @DisplayName("Should return empty list when no health facilities exist for county id")
    void shouldReturnEmptyListWhenNoHealthFacilitiesExistForCountyId() {
        List<HealthFacilityDTO> mockFacilities = new ArrayList<>();
        SearchRequestDTO requestDTO = new SearchRequestDTO();

        when(healthFacilityService.getAllHealthFacilitiesByCountyId(requestDTO)).thenReturn(mockFacilities);

        SuccessResponse<HealthFacilityDTO> response = adminController.getAllHealthFacilities(requestDTO);

        assertNotNull(response);
    }

    @Test
    void deleteHealthFacility() {
        //given
        SearchRequestDTO requestDTO = new SearchRequestDTO();

        //when
        when(healthFacilityService.deleteHealthFacility(requestDTO)).thenReturn(TestConstants.STRING_ONE);

        //then
        ResponseEntity<String> response = adminController.deleteHealthFacility(requestDTO);
        Assertions.assertNotNull(response);
    }
    
    @Test
    public void getCounties() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<CountyDTO> mockedCounties = new ResponseListDTO<>();
        when(countyService.getCounties(request)).thenReturn(mockedCounties);
        SuccessResponse<CountyDTO> response = adminController.getCounties(request);
        assertNotNull(response);
    }

    @Test
    void testValidateHealthFacility() {
        SearchRequestDTO requestDTO = new SearchRequestDTO();

        doNothing().when(healthFacilityService).validateHealthFacility(requestDTO);
        SuccessResponse<String> response = adminController.validateHealthFacility(requestDTO);
        Assertions.assertNotNull(response);

    }

    @Test
    public void getCountyList() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<CountyListDTO> mockedCounties = new ResponseListDTO<>();
        when(countyService.getCountyList(request)).thenReturn(mockedCounties);
        SuccessResponse<CountyListDTO> response = adminController.getCountyList(request);
        assertNotNull(response);
    }

    @Test
    void testGetFacilityVillageIdsByTenantId() {
        when(healthFacilityService.getFacilityVillageIdsByTenantId()).thenReturn(List.of(TestConstants.ONE));

        List<Long> response = adminController.getFacilityVillageIdsByTenantId();
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.ONE, response.size());
    }

    @Test
    public void getCountyDetails() {
        SearchRequestDTO request = new SearchRequestDTO();
        CountyDTO mockedCountyDetails = new CountyDTO();
        when(countyService.getCountyDetails(request)).thenReturn(mockedCountyDetails);
        SuccessResponse<CountyDTO> response = adminController.getCountyDetails(request);
        assertNotNull(response);
    }

    @Test
    public void addCounty() {
        CountyRequestDTO request = new CountyRequestDTO();
        County mockedcounty = new County();
        when(countyService.createCounty(request)).thenReturn(mockedcounty);
        County county = adminController.addCounty(request);
        assertNotNull(county);
    }

    @Test
    public void updateCounty() {
        CountyRequestDTO request = new CountyRequestDTO();
        County mockedcounty = new County();
        when(countyService.updateCounty(request)).thenReturn(mockedcounty);
        SuccessResponse<County> response = adminController.updateCounty(request);
        assertNotNull(response);
    }

    @Test
    public void deactivateCounty() {
        CountyRequestDTO request = new CountyRequestDTO();
        when(countyService.activateOrDeactivateCounty(request)).thenReturn(true);
        SuccessResponse<String> response = adminController.deactivateCounty(request);
        assertNotNull(response);
    }

    @Test
    public void activateCountyById() {
        CountyRequestDTO request = new CountyRequestDTO();
        when(countyService.activateOrDeactivateCounty(request)).thenReturn(true);
        SuccessResponse<String> response = adminController.activateCountyById(request);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilityFilterListWithResults() {
        //given
        SearchRequestDTO requestDto = TestDataProvider.getSearchRequestDTO();
        List<HealthFacilityFilterDTO> healthFacilityFilterDTOs = List.of(new HealthFacilityFilterDTO());
        ResponseListDTO<HealthFacilityFilterDTO> responseListDTO = new ResponseListDTO<>(healthFacilityFilterDTOs, Long.valueOf(healthFacilityFilterDTOs.size()));

        //when
        when(healthFacilityService.getHealthFacilitiesFilter(requestDto)).thenReturn(responseListDTO);

        //then
        SuccessResponse<HealthFacilityFilterDTO> response = adminController.getHealthFacilityFilterList(requestDto);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilityFilterListWithNoResults() {
        SearchRequestDTO requestDto = TestDataProvider.getSearchRequestDTO();
        ResponseListDTO<HealthFacilityFilterDTO> responseListDTO = new ResponseListDTO<>(Collections.emptyList(), 0L);

        //when
        when(healthFacilityService.getHealthFacilitiesFilter(requestDto)).thenReturn(responseListDTO);

        //then
        SuccessResponse<HealthFacilityFilterDTO> response = adminController.getHealthFacilityFilterList(requestDto);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    public void getDeactivatedCounty() {
        SearchRequestDTO searchRequestDto = new SearchRequestDTO();
        ResponseListDTO<CountyDTO> mockedCounties = new ResponseListDTO<>();
        when(countyService.getDeactivatedCounties(searchRequestDto)).thenReturn(mockedCounties);
        SuccessResponse<CountyDTO> response = adminController.getDeactivatedCounties(searchRequestDto);
        Assertions.assertNotNull(response);
    }

    @Test
    public void getAllSubCounties() {
        SearchRequestDTO searchRequestDto = new SearchRequestDTO();
        ResponseListDTO<SubCountyDTO> mockedSubCounties = new ResponseListDTO<>();
        when(subCountyService.getAllSubCounties(searchRequestDto)).thenReturn(mockedSubCounties);
        SuccessResponse<SubCountyDTO> response = adminController.getAllSubCounties(searchRequestDto);
        Assertions.assertNotNull(response);
    }

    @Test
    public void getSubCounties() {
        SubCountyRequestDTO subCountyRequestDTO = new SubCountyRequestDTO();
        ResponseListDTO<SubCountyDTO> mockedSubCounties = new ResponseListDTO<>();
        when(subCountyService.getSubCountyList(subCountyRequestDTO)).thenReturn(mockedSubCounties);
        SuccessResponse<SubCountyDTO> response = adminController.getSubCounties(subCountyRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    public void updateSubCounty() {
        SubCountyRequestDTO subCountyRequestDTO = new SubCountyRequestDTO();
        SubCounty mockedSubCounty = new SubCounty();
        when(modelMapper.map(subCountyRequestDTO, SubCounty.class)).thenReturn(mockedSubCounty);
        when(subCountyService.updateSubCounty(mockedSubCounty)).thenReturn(mockedSubCounty);
        SuccessResponse<SubCounty> response = adminController.updateSubCounty(subCountyRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    public void createSubCounty() {
        SubCountyRequestDTO subCountyRequestDTO = new SubCountyRequestDTO();
        SubCounty mockedSubCounty = new SubCounty();
        when(modelMapper.map(subCountyRequestDTO, SubCounty.class)).thenReturn(mockedSubCounty);
        when(subCountyService.createSubCounty(mockedSubCounty)).thenReturn(mockedSubCounty);
        SubCounty response = adminController.createSubCounty(subCountyRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    public void getSubCountyDetails() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        SubCountyDTO mockedSubCountyDetails = new SubCountyDTO();
        when(subCountyService.getSubCountyDetails(searchRequestDTO)).thenReturn(mockedSubCountyDetails);
        SuccessResponse<SubCountyDTO> response = adminController.getSubCountyDetails(searchRequestDTO);
        Assertions.assertNotNull(response);
    }
}

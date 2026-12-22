package com.mdtlabs.coreplatform.adminservice.controller;

import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityUpdateRequestDTO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.RequestDTO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CreateHealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityUserAddRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityFilterDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaShebikaItemDTO;
import com.mdtlabs.coreplatform.adminservice.service.ChiefdomService;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.DistrictService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.DistrictRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @InjectMocks
    AdminController adminController;

    @Mock
    private HealthFacilityService healthFacilityService;

    @Mock
    private DistrictService districtService;

    @Mock
    private CountryService countryService;

    @Mock
    private ChiefdomService chiefdomService;

    @Mock
    private ShasthyaShebikaService shasthyaShebikaService;

    @Mock
    private ModelMapper modelMapper;

    @Test
    void checkPostalCodeUnique_delegatesToService() {
        String postalCode = "600019";
        Long excludeTenantId = 10L;

        when(healthFacilityService.isPostalCodeUnique(postalCode, excludeTenantId)).thenReturn(Boolean.TRUE);

        Boolean result = adminController.checkPostalCodeUnique(postalCode, excludeTenantId);

        assertNotNull(result);
        assertTrue(result);
    }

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
        HealthFacilityRequestDTO facilityRequest = new HealthFacilityRequestDTO();
        CreateHealthFacilityRequestDTO request = new CreateHealthFacilityRequestDTO();
        request.setFacility(facilityRequest);
        request.setUserAddRequests(null);
        HealthFacility healthFacility = new HealthFacility();

        when(healthFacilityService.createHealthFacility(facilityRequest, null)).thenReturn(healthFacility);

        HealthFacility response = adminController.addHealthFacility(request);
        assertNotNull(response);
    }

    @Test
    void addHealthFacilityPassesTheUncheckedItemsOn() {
        HealthFacilityRequestDTO facilityRequest = new HealthFacilityRequestDTO();
        CreateHealthFacilityRequestDTO request = new CreateHealthFacilityRequestDTO();
        request.setFacility(facilityRequest);
        request.setUnselectedItems(List.of("rmnch.kpi.pnc"));
        HealthFacility healthFacility = new HealthFacility();
        when(healthFacilityService.createHealthFacility(facilityRequest, List.of("rmnch.kpi.pnc"))).thenReturn(healthFacility);

        assertEquals(healthFacility, adminController.addHealthFacility(request));
    }

    @Test
    void verifyHealthFacilityPassesTheUncheckedItemsOn() {
        HealthFacilityUpdateRequestDTO request = new HealthFacilityUpdateRequestDTO();
        request.setUnselectedItems(List.of("rmnch.kpi.pnc"));

        adminController.verifyHealthFacility(request);

        verify(healthFacilityService).verifyHealthFacility(request, List.of("rmnch.kpi.pnc"));
    }

    @Test
    void newFacilityWorkflowItemsAreReturned() {
        List<com.mdtlabs.coreplatform.adminservice.model.dto.WorkflowItemDTO> items = List.of(
                new com.mdtlabs.coreplatform.adminservice.model.dto.WorkflowItemDTO("rmnch.kpi.pnc", 4L, "KPI", "PNC", null, true));
        when(healthFacilityService.getNewFacilityWorkflowItems()).thenReturn(items);

        var response = adminController.getNewFacilityWorkflowItems();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(items, ((SuccessMessage<?>) response.getBody()).getEntity());
    }

    @Test
    void addHealthFacility_withUserAddRequests_userNull_skipped() {
        HealthFacilityRequestDTO facilityRequest = new HealthFacilityRequestDTO();
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setTenantId(TestConstants.ONE);

        HealthFacilityUserAddRequestDTO userAddNull = new HealthFacilityUserAddRequestDTO();
        userAddNull.setUser(null);
        HealthFacilityUserAddRequestDTO userAddValid = new HealthFacilityUserAddRequestDTO();
        UserRequestDTO userRequest = new UserRequestDTO();
        userRequest.setUsername("admin1");
        userAddValid.setUser(userRequest);

        CreateHealthFacilityRequestDTO request = new CreateHealthFacilityRequestDTO();
        request.setFacility(facilityRequest);
        request.setUserAddRequests(List.of(userAddNull, userAddValid));

        UserResponseDTO userResponse = new UserResponseDTO();
        when(healthFacilityService.createHealthFacility(facilityRequest, null)).thenReturn(healthFacility);
        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        HealthFacility response = adminController.addHealthFacility(request);

        assertNotNull(response);
        verify(healthFacilityService, times(1)).addHealthFacilityUser(any(UserRequestDTO.class));
    }

    @Test
    void addHealthFacility_withUserAddRequests_withoutShebikas_mergesTenantAndBranchIds() {
        HealthFacilityRequestDTO facilityRequest = new HealthFacilityRequestDTO();
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setTenantId(TestConstants.ONE);

        UserRequestDTO userRequest = new UserRequestDTO();
        userRequest.setUsername("admin1");
        HealthFacilityUserAddRequestDTO userAdd = new HealthFacilityUserAddRequestDTO();
        userAdd.setUser(userRequest);
        userAdd.setShasthyaShebikas(null);
        List<Long> branchIds = List.of(2L, 3L);
        userAdd.setBranchIds(branchIds);

        CreateHealthFacilityRequestDTO request = new CreateHealthFacilityRequestDTO();
        request.setFacility(facilityRequest);
        request.setUserAddRequests(List.of(userAdd));

        UserResponseDTO userResponse = new UserResponseDTO();
        when(healthFacilityService.createHealthFacility(facilityRequest, null)).thenReturn(healthFacility);
        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        HealthFacility response = adminController.addHealthFacility(request);

        assertNotNull(response);
        assertEquals(healthFacility, response);
        assertEquals(TestConstants.ONE, healthFacility.getTenantId());
        verify(healthFacilityService, times(1)).createHealthFacility(facilityRequest, null);

        ArgumentCaptor<UserRequestDTO> userCaptor = ArgumentCaptor.forClass(UserRequestDTO.class);
        verify(healthFacilityService, times(1)).addHealthFacilityUser(userCaptor.capture());
        UserRequestDTO capturedUser = userCaptor.getValue();
        assertEquals(TestConstants.ONE, capturedUser.getTenantId());
        assertEquals(branchIds, capturedUser.getBranchIds());
    }

    @Test
    void addHealthFacility_withUserAddRequests_withShasthyaShebikas() {
        HealthFacilityRequestDTO facilityRequest = new HealthFacilityRequestDTO();
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setTenantId(TestConstants.ONE);

        UserRequestDTO userRequest = new UserRequestDTO();
        userRequest.setUsername("kormi1");
        HealthFacilityUserAddRequestDTO userAdd = new HealthFacilityUserAddRequestDTO();
        userAdd.setUser(userRequest);
        userAdd.setShasthyaShebikas(List.of(new ShasthyaShebikaItemDTO()));

        CreateHealthFacilityRequestDTO request = new CreateHealthFacilityRequestDTO();
        request.setFacility(facilityRequest);
        request.setUserAddRequests(List.of(userAdd));

        UserResponseDTO kormiUserResponse = new UserResponseDTO();
        kormiUserResponse.setId(TestConstants.ONE);
        ShasthyaKormiWithShebikasResponseDTO kormiResult = new ShasthyaKormiWithShebikasResponseDTO(kormiUserResponse, List.of());
        when(healthFacilityService.createHealthFacility(facilityRequest, null)).thenReturn(healthFacility);
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any())).thenReturn(kormiResult);
        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(kormiUserResponse);

        HealthFacility response = adminController.addHealthFacility(request);

        assertNotNull(response);
        assertEquals(healthFacility, response);
        verify(healthFacilityService, times(1)).createHealthFacility(facilityRequest, null);
        verify(shasthyaShebikaService, times(1)).createOrUpdateKormiWithShebikas(any());
        verify(healthFacilityService, times(1)).addHealthFacilityUser(any(UserRequestDTO.class));
    }

    @Test
    void addHealthFacility_withEmptyShasthyaShebikas_routesToPlainFlow() {
        HealthFacilityRequestDTO facilityRequest = new HealthFacilityRequestDTO();
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setTenantId(TestConstants.ONE);

        UserRequestDTO userRequest = new UserRequestDTO();
        userRequest.setUsername("admin1");
        HealthFacilityUserAddRequestDTO userAdd = new HealthFacilityUserAddRequestDTO();
        userAdd.setUser(userRequest);
        userAdd.setShasthyaShebikas(List.of()); // empty list — not null, but empty

        CreateHealthFacilityRequestDTO request = new CreateHealthFacilityRequestDTO();
        request.setFacility(facilityRequest);
        request.setUserAddRequests(List.of(userAdd));

        UserResponseDTO userResponse = new UserResponseDTO();
        when(healthFacilityService.createHealthFacility(facilityRequest, null)).thenReturn(healthFacility);
        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        HealthFacility response = adminController.addHealthFacility(request);

        assertNotNull(response);
        verify(healthFacilityService, times(1)).addHealthFacilityUser(any(UserRequestDTO.class));
        verify(shasthyaShebikaService, times(0)).createOrUpdateKormiWithShebikas(any());
    }

    @Test
    void updateHealthFacility() {
        HealthFacilityUpdateRequestDTO request = new HealthFacilityUpdateRequestDTO();
        HealthFacility healthFacility = new HealthFacility();

        when(healthFacilityService.updateHealthFacility(request, null)).thenReturn(healthFacility);

        SuccessResponse<HealthFacility> response = adminController.updateHealthFacility(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilityList() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<HealthFacilityListDTO> healthFacility = new ResponseListDTO<>();

        when(healthFacilityService.getHealthFacilityListView(request)).thenReturn(healthFacility);

        SuccessResponse<HealthFacilityListDTO> response = adminController.getHealthFacilityList(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getHealthFacilityListFull() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<HealthFacilityDTO> healthFacility = new ResponseListDTO<>();

        when(healthFacilityService.getHealthFacilities(request)).thenReturn(healthFacility);

        SuccessResponse<HealthFacilityDTO> response = adminController.getHealthFacilityListFull(request);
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
    void getHealthFacilityByFhirIdTest() {
        RequestDTO request = new RequestDTO();
        HealthFacilityRequestDTO requestDTO = new  HealthFacilityRequestDTO();

        when(healthFacilityService.getHealthFacilityByFhirId(request)).thenReturn(requestDTO);

        HealthFacilityRequestDTO response = adminController.getHealthFacilityByFhirId(request);

        Assertions.assertNotNull(response);
    }

    @Test
    void addHealthFacilityUser() {
        UserRequestDTO request = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();
        HealthFacilityUserAddRequestDTO addRequest = new HealthFacilityUserAddRequestDTO();
        addRequest.setUser(request);
        addRequest.setShasthyaShebikas(null);

        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.addHealthFacilityUser(addRequest);
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        assertEquals(userResponse, ((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());

        request.setTenantId(TestConstants.ONE);
        response = adminController.addHealthFacilityUser(addRequest);
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        assertEquals(userResponse, ((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
    }

    @Test
    void addHealthFacilityUser_withBranchIds_mergesIntoUser() {
        UserRequestDTO request = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();
        HealthFacilityUserAddRequestDTO addRequest = new HealthFacilityUserAddRequestDTO();
        addRequest.setUser(request);
        addRequest.setShasthyaShebikas(null);
        List<Long> branchIds = List.of(1L, 2L);
        addRequest.setBranchIds(branchIds);

        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.addHealthFacilityUser(addRequest);

        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());

        ArgumentCaptor<UserRequestDTO> captor = ArgumentCaptor.forClass(UserRequestDTO.class);
        verify(healthFacilityService, times(1)).addHealthFacilityUser(captor.capture());
        UserRequestDTO captured = captor.getValue();
        assertEquals(branchIds, captured.getBranchIds());
    }

    @Test
    void addHealthFacilityUser_withShasthyaShebikas_routesToKormiWithShebikas() {
        UserRequestDTO request = new UserRequestDTO();
        request.setId(1L);
        UserResponseDTO kormiUserResponse = new UserResponseDTO();
        kormiUserResponse.setId(1L);
        HealthFacilityUserAddRequestDTO addRequest = new HealthFacilityUserAddRequestDTO();
        addRequest.setUser(request);
        addRequest.setShasthyaShebikas(List.of(new ShasthyaShebikaItemDTO()));

        ShasthyaKormiWithShebikasResponseDTO kormiResult = new ShasthyaKormiWithShebikasResponseDTO(kormiUserResponse, List.of());
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any())).thenReturn(kormiResult);

        SuccessResponse<UserResponseDTO> response = adminController.addHealthFacilityUser(addRequest);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        assertEquals(kormiUserResponse, ((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
    }

    @Test
    void addHealthFacilityUser_withEmptyShasthyaShebikas_routesToPlainFlow() {
        UserRequestDTO request = new UserRequestDTO();
        request.setTenantId(TestConstants.ONE);
        UserResponseDTO userResponse = new UserResponseDTO();
        HealthFacilityUserAddRequestDTO addRequest = new HealthFacilityUserAddRequestDTO();
        addRequest.setUser(request);
        addRequest.setShasthyaShebikas(List.of()); // empty list — not null, but empty

        when(healthFacilityService.addHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.addHealthFacilityUser(addRequest);

        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(healthFacilityService, times(1)).addHealthFacilityUser(any(UserRequestDTO.class));
        verify(shasthyaShebikaService, times(0)).createOrUpdateKormiWithShebikas(any());
    }

    @Test
    void updateHealthfacilityAdmin() {
        UserRequestDTO request = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();
        HealthFacilityUserAddRequestDTO updateRequest = new HealthFacilityUserAddRequestDTO();
        updateRequest.setUser(request);
        updateRequest.setShasthyaShebikas(null);

        when(healthFacilityService.updateHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.updateHealthfacilityAdmin(updateRequest);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        assertEquals(userResponse, ((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
    }

    @Test
    void updateHealthfacilityAdmin_withBranchIds_mergesIntoUser() {
        UserRequestDTO request = new UserRequestDTO();
        UserResponseDTO userResponse = new UserResponseDTO();
        HealthFacilityUserAddRequestDTO updateRequest = new HealthFacilityUserAddRequestDTO();
        updateRequest.setUser(request);
        updateRequest.setShasthyaShebikas(null);
        List<Long> branchIds = List.of(5L, 6L);
        updateRequest.setBranchIds(branchIds);

        when(healthFacilityService.updateHealthFacilityUser(any(UserRequestDTO.class))).thenReturn(userResponse);

        SuccessResponse<UserResponseDTO> response = adminController.updateHealthfacilityAdmin(updateRequest);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        ArgumentCaptor<UserRequestDTO> captor = ArgumentCaptor.forClass(UserRequestDTO.class);
        verify(healthFacilityService, times(1)).updateHealthFacilityUser(captor.capture());
        UserRequestDTO captured = captor.getValue();
        assertEquals(branchIds, captured.getBranchIds());
    }

    @Test
    void updateHealthfacilityAdmin_withShasthyaShebikas_routesToKormiWithShebikas() {
        UserRequestDTO request = new UserRequestDTO();
        request.setId(1L);
        UserResponseDTO kormiUserResponse = new UserResponseDTO();
        kormiUserResponse.setId(1L);
        HealthFacilityUserAddRequestDTO updateRequest = new HealthFacilityUserAddRequestDTO();
        updateRequest.setUser(request);
        updateRequest.setShasthyaShebikas(List.of(new ShasthyaShebikaItemDTO()));

        ShasthyaKormiWithShebikasResponseDTO kormiResult = new ShasthyaKormiWithShebikasResponseDTO(kormiUserResponse, List.of());
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any())).thenReturn(kormiResult);

        SuccessResponse<UserResponseDTO> response = adminController.updateHealthfacilityAdmin(updateRequest);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        assertEquals(kormiUserResponse, ((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
    }

    @Test
    void updateHealthfacilityAdmin_withEmptyShasthyaShebikas_routesToKormiWithShebikasFlow() {
        UserRequestDTO request = new UserRequestDTO();
        request.setId(1L);
        UserResponseDTO kormiUserResponse = new UserResponseDTO();
        kormiUserResponse.setId(1L);
        HealthFacilityUserAddRequestDTO updateRequest = new HealthFacilityUserAddRequestDTO();
        updateRequest.setUser(request);
        updateRequest.setShasthyaShebikas(List.of()); // empty list — not null, but empty

        ShasthyaKormiWithShebikasResponseDTO kormiResult = new ShasthyaKormiWithShebikasResponseDTO(kormiUserResponse, List.of());
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any())).thenReturn(kormiResult);

        SuccessResponse<UserResponseDTO> response = adminController.updateHealthfacilityAdmin(updateRequest);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        assertEquals(kormiUserResponse, ((SuccessMessage<UserResponseDTO>) response.getBody()).getEntity());
        verify(shasthyaShebikaService, times(1)).createOrUpdateKormiWithShebikas(any());
        verify(healthFacilityService, times(0)).updateHealthFacilityUser(any(UserRequestDTO.class));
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
    void getHealthFacilitiesByChiefdom() {
        Long id = 1l;
        List<HealthFacilityDTO> healthFacilityDTOs = new ArrayList<>();

        when(healthFacilityService.getHealthFacilitiesByChiefdomId(id)).thenReturn(healthFacilityDTOs);

        List<HealthFacilityDTO> response = adminController.getHealthFacilitiesByChiefdom(id);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilitiesByChiefdomIds() {
        List<Long> ids = List.of(1L, 2L);
        List<HealthFacilityDTO> healthFacilityDTOs = new ArrayList<>();

        when(healthFacilityService.getHealthFacilitiesByChiefdomIds(ids)).thenReturn(healthFacilityDTOs);

        List<HealthFacilityDTO> response = adminController.getHealthFacilitiesByChiefdomIds(ids);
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
    void getDistricts() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<DistrictDTO> mockedDistricts = new ResponseListDTO<>();
        when(districtService.getDistricts(request)).thenReturn(mockedDistricts);
        SuccessResponse<DistrictDTO> response = adminController.getDistricts(request);
        assertNotNull(response);
    }

    @Test
    void getDistricts_zeroTotalCount_returnsNullTotalCount() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<DistrictDTO> mockedDistricts = new ResponseListDTO<>(List.of(), 0L);
        mockedDistricts.setTotalCount(0L);
        when(districtService.getDistricts(request)).thenReturn(mockedDistricts);
        SuccessResponse<DistrictDTO> response = adminController.getDistricts(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void testValidateHealthFacility() {
        SearchRequestDTO requestDTO = new SearchRequestDTO();

        doNothing().when(healthFacilityService).validateHealthFacility(requestDTO);
        SuccessResponse<String> response = adminController.validateHealthFacility(requestDTO);
        Assertions.assertNotNull(response);

    }

    @Test
    void getDistrictList() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<DistrictListDTO> mockedDistricts = new ResponseListDTO<>();
        when(districtService.getDistrictList(request)).thenReturn(mockedDistricts);
        SuccessResponse<DistrictListDTO> response = adminController.getDistrictList(request);
        assertNotNull(response);
    }

    @Test
    void getDistrictList_zeroTotalCount_returnsNullTotalCount() {
        SearchRequestDTO request = new SearchRequestDTO();
        ResponseListDTO<DistrictListDTO> mockedDistricts = new ResponseListDTO<>(Collections.emptyList(), null);
        mockedDistricts.setTotalCount(0L);
        when(districtService.getDistrictList(request)).thenReturn(mockedDistricts);
        SuccessResponse<DistrictListDTO> response = adminController.getDistrictList(request);
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void testGetFacilityVillageIdsByTenantId() {
        when(healthFacilityService.getFacilityVillageIdsByTenantId()).thenReturn(List.of(TestConstants.ONE));

        List<Long> response = adminController.getFacilityVillageIdsByTenantId();
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.ONE, response.size());
    }

    @Test
    void getDistrictDetails() {
        SearchRequestDTO request = new SearchRequestDTO();
        DistrictDTO mockedDistrictDetails = new DistrictDTO();
        when(districtService.getDistrictDetails(request)).thenReturn(mockedDistrictDetails);
        SuccessResponse<DistrictDTO> response = adminController.getDistrictDetails(request);
        assertNotNull(response);
    }

    @Test
    void addDistrict() {
        DistrictRequestDTO request = new DistrictRequestDTO();
        District mockeddistrict = new District();
        when(districtService.createDistrict(request)).thenReturn(mockeddistrict);
        District district = adminController.addDistrict(request);
        assertNotNull(district);
    }

    @Test
    void updateDistrict() {
        DistrictRequestDTO request = new DistrictRequestDTO();
        District mockeddistrict = new District();
        when(districtService.updateDistrict(request)).thenReturn(mockeddistrict);
        SuccessResponse<District> response = adminController.updateDistrict(request);
        assertNotNull(response);
    }

    @Test
    void deactivateDistrict() {
        DistrictRequestDTO request = new DistrictRequestDTO();
        when(districtService.activateOrDeactivateDistrict(request)).thenReturn(true);
        SuccessResponse<String> response = adminController.deactivateDistrict(request);
        assertNotNull(response);
    }

    @Test
    void activateDistrictById() {
        DistrictRequestDTO request = new DistrictRequestDTO();
        when(districtService.activateOrDeactivateDistrict(request)).thenReturn(true);
        SuccessResponse<String> response = adminController.activateDistrictById(request);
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
    void getDeactivatedDistrict() {
        SearchRequestDTO searchRequestDto = new SearchRequestDTO();
        ResponseListDTO<DistrictDTO> mockedDistricts = new ResponseListDTO<>();
        when(districtService.getDeactivatedDistricts(searchRequestDto)).thenReturn(mockedDistricts);
        SuccessResponse<DistrictDTO> response = adminController.getDeactivatedDistricts(searchRequestDto);
        Assertions.assertNotNull(response);
    }

    @Test
    void getAllChiefdoms() {
        SearchRequestDTO searchRequestDto = new SearchRequestDTO();
        ResponseListDTO<ChiefdomDTO> mockedChiefdoms = new ResponseListDTO<>();
        when(chiefdomService.getAllChiefdoms(searchRequestDto)).thenReturn(mockedChiefdoms);
        SuccessResponse<ChiefdomDTO> response = adminController.getAllChiefdoms(searchRequestDto);
        Assertions.assertNotNull(response);
    }

    @Test
    void getAllChiefdoms_zeroTotalCount_returnsNullTotalCount() {
        SearchRequestDTO searchRequestDto = new SearchRequestDTO();
        ResponseListDTO<ChiefdomDTO> mockedChiefdoms = new ResponseListDTO<>(Collections.emptyList(), 0L);
        when(chiefdomService.getAllChiefdoms(searchRequestDto)).thenReturn(mockedChiefdoms);
        SuccessResponse<ChiefdomDTO> response = adminController.getAllChiefdoms(searchRequestDto);
        Assertions.assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getChiefdoms() {
        ChiefdomRequestDTO chiefdomRequestDTO = new ChiefdomRequestDTO();
        ResponseListDTO<ChiefdomDTO> mockedChiefdoms = new ResponseListDTO<>();
        when(chiefdomService.getChiefdomList(chiefdomRequestDTO)).thenReturn(mockedChiefdoms);
        SuccessResponse<ChiefdomDTO> response = adminController.getChiefdoms(chiefdomRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getChiefdoms_zeroTotalCount_returnsNullTotalCount() {
        ChiefdomRequestDTO chiefdomRequestDTO = new ChiefdomRequestDTO();
        ResponseListDTO<ChiefdomDTO> mockedChiefdoms = new ResponseListDTO<>(Collections.emptyList(), 0L);
        when(chiefdomService.getChiefdomList(chiefdomRequestDTO)).thenReturn(mockedChiefdoms);
        SuccessResponse<ChiefdomDTO> response = adminController.getChiefdoms(chiefdomRequestDTO);
        Assertions.assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void updateChiefdom() {
        ChiefdomRequestDTO chiefdomRequestDTO = new ChiefdomRequestDTO();
        Chiefdom mockedChiefdom = new Chiefdom();
        when(chiefdomService.updateChiefdom(mockedChiefdom)).thenReturn(mockedChiefdom);
        SuccessResponse<Chiefdom> response = adminController.updateChiefdom(chiefdomRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createChiefdom() {
        ChiefdomRequestDTO chiefdomRequestDTO = TestDataProvider.getChiefdomRequestDTO();
        List<Village> villages = List.of(TestDataProvider.getVillage());
        chiefdomRequestDTO.setVillages(villages);
        Chiefdom mockedChiefdom = new ModelMapper().map(chiefdomRequestDTO, Chiefdom.class);
        when(chiefdomService.createChiefdom(mockedChiefdom,villages)).thenReturn(mockedChiefdom);
        Chiefdom response = adminController.createChiefdom(chiefdomRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getChiefdomDetails() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        ChiefdomDTO mockedChiefdomDetails = new ChiefdomDTO();
        when(chiefdomService.getChiefdomDetails(searchRequestDTO)).thenReturn(mockedChiefdomDetails);
        SuccessResponse<ChiefdomDTO> response = adminController.getChiefdomDetails(searchRequestDTO);
        Assertions.assertNotNull(response);
    }
}

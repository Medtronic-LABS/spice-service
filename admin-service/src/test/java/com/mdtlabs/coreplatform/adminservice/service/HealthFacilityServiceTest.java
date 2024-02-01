package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionDataDTO;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.HealthFacilityServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

@ExtendWith(MockitoExtension.class)
public class HealthFacilityServiceTest {
    
    @InjectMocks
    HealthFacilityServiceImpl healthFacilityService;

    @Mock
    UserServiceApiInterface userServiceApiInterface;

    @Mock
    HealthFacilityRepository healthFacilityRepository;

    @Mock
    VillageRepository villageRepository;

    @Mock
    ModelMapper modelMapper;

    @Mock
    ClinicalWorkflowService clinicalWorkflowService;

    @Test
    void testcreateHealthFacility() {
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        List<Long> workflowids = List.of(1l);
        requestDTO.setClinicalWorkflowIds(workflowids);
        List<ClinicalWorkflow> clinicalWorkflows = List.of(TestDataProvider.getClinicalWorkflow());


        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.setClinicalWorkflows(clinicalWorkflows);
        List<Village> villages = List.of(TestDataProvider.getVillage());

        when(villageRepository.findByIdInAndIsDeletedAndIsActive(requestDTO.getLinkedVillageIds(), false, true)).thenReturn(villages);
        when(healthFacilityRepository.save(healthFacility)).thenReturn(healthFacility);
        when(clinicalWorkflowService.getWorkflowsByIds(workflowids)).thenReturn(clinicalWorkflows);

        HealthFacility response = healthFacilityService.createHealthFacility(requestDTO);
        assertNotNull(response);
    }

    @Test
    void testgetHealthFacilityDetails () {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();

        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(null);
        assertThrows(DataNotFoundException.class, () -> healthFacilityService.getHealthFacilityDetails(requestDTO));

        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);

        HealthFacilityDTO response = healthFacilityService.getHealthFacilityDetails(requestDTO);
        assertNotNull(response);

        requestDTO.setId(null);
        assertThrows(BadRequestException.class, () -> healthFacilityService.getHealthFacilityDetails(requestDTO));

        requestDTO.setId(1l);
        requestDTO.setTenantId(null);
        assertThrows(BadRequestException.class, () -> healthFacilityService.getHealthFacilityDetails(requestDTO));


    }

    @Test
    void testupdateHealthFacility() {
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();

        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(null);
        assertThrows(DataNotFoundException.class, () -> healthFacilityService.updateHealthFacility(requestDTO));

        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
        when(healthFacilityRepository.save(healthFacility)).thenReturn(healthFacility);

        HealthFacility response = healthFacilityService.updateHealthFacility(requestDTO);
        assertNotNull(response);
    }

    @Test
    void testgetHealthFacilities() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm("abc");
        requestDTO.setLimit(10);
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN,
        Sort.by("updatedAt").descending());
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());
        Page<HealthFacility> hfPage = new PageImpl<>(healthFacilities);

        List<Long> tenantIds = new ArrayList<>();
        when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
        when(healthFacilityRepository.getHealthFacilities(requestDTO.getCountryId(), tenantIds, requestDTO.getSearchTerm() , pageable)).thenReturn(hfPage);

        ResponseListDTO<HealthFacilityDTO> responseListDTO = healthFacilityService.getHealthFacilities(requestDTO);
        assertNotNull(responseListDTO);

        requestDTO.setLimit(0);
        pageable = null;
        when(healthFacilityRepository.getHealthFacilities(requestDTO.getCountryId(), tenantIds, requestDTO.getSearchTerm() , pageable)).thenReturn(hfPage);
        responseListDTO = healthFacilityService.getHealthFacilities(requestDTO);
        assertNotNull(responseListDTO);

        when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(false);
        responseListDTO = healthFacilityService.getHealthFacilities(requestDTO);
        assertNotNull(responseListDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void testAddAdmin() {
        UserRequestDTO requestDTO = TestDataProvider.getUserRequestDTO();
        ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(new UserResponseDTO(), HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(userServiceApiInterface.addAdmin(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), requestDTO)).thenReturn(responseEntity);

        UserResponseDTO responseDTO =healthFacilityService.addHealthFacilityUser(requestDTO);
        assertNotNull(responseDTO);
        TestDataProvider.cleanUp();
    }

    @Test 
    void updateAdmin() {
        UserRequestDTO requestDTO = TestDataProvider.getUserRequestDTO();
        ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(new UserResponseDTO(), HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(userServiceApiInterface.updateAdmin(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), requestDTO)).thenReturn(responseEntity);

        UserResponseDTO responseDTO =healthFacilityService.updateHealthFacilityUser(requestDTO);
        assertNotNull(responseDTO);
        TestDataProvider.cleanUp();

    }

    @Test
    void testDeleteAdmin () {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(new UserResponseDTO(), HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(userServiceApiInterface.removeAdmin(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), requestDTO)).thenReturn(responseEntity);

        UserResponseDTO responseDTO =healthFacilityService.deleteHealthFacilityAdmin(requestDTO);
        assertNotNull(responseDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void test() {
        Village v = new Village();
        v.setId(2l);
        v.setName("Village");
        District d = new District();
        d.setName("district");
        d.setId(1l);
        v.setDistrict(d);
        Country c = new Country();
        c.setName("country");
        c.setId(1l);
        v.setCountry(c);
        Chiefdom cd = new Chiefdom();
        cd.setName("chiefdom");
        cd.setId(1l);
        v.setChiefdom(cd);

        System.out.println(new ModelMapper().map(v, RegionDataDTO.class));
    }

}

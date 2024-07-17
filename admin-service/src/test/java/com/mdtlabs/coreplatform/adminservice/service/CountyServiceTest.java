package com.mdtlabs.coreplatform.adminservice.service;


import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.common.TestCommonMethods;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyListDTO;
import com.mdtlabs.coreplatform.adminservice.repository.CountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.CountyServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.HealthFacilityServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.SubCountyServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountyRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OrganizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.internal.InheritingConfiguration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class CountyServiceTest {
    
    @InjectMocks
    CountyServiceImpl countyService;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private CountyRepository countyRepository;

    @Mock
    private UserServiceApiInterface userApiInterface;

    @Mock
    private HealthFacilityServiceImpl healthFacilityService;

    @Mock
    private SubCountyServiceImpl subCountyService;


    @Test
    void testCreateCounty() {
        //given
        CountyRequestDTO countyRequestDTO = TestDataProvider.getCountyRequestDTO();
        County county = new County();
        county.setName("test");

        //when
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(countyRequestDTO, County.class)).thenReturn(county);
        when(countyRepository.save(county)).thenReturn(county);

        //then
        County actualCounty = countyService.createCounty(countyRequestDTO);
        assertNotNull(actualCounty);
        assertEquals(countyRequestDTO.getName(), actualCounty.getName());
    }

    @Test
    void testGetCounties() {
        //given
        String searchTerm = "test";
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDto(searchTerm, Constants.ZERO,
                TestConstants.TEN);
        searchRequestDTO.setTenantId(TestConstants.ONE);
        String formattedSearchTerm = searchRequestDTO.getSearchTerm();
        Organization organization = TestDataProvider.getOrganization();
        ResponseEntity<Organization> expectedOrganization = new ResponseEntity<>(organization, HttpStatus.OK);
        Page<County> pages = new PageImpl<>(TestDataProvider.getCounties());
        List<CountyDTO> countyDTOs = pages.stream().map(page -> modelMapper.map(page, CountyDTO.class)).toList();
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN, (Constants.BOOLEAN_FALSE ?
                Sort.by(Constants.UPDATED_AT)
                        .ascending() : Sort.by(Constants.UPDATED_AT).descending()));

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidation(searchTerm);

        when(userApiInterface.getOrganizationById(TestConstants.TEST_TOKEN, TestConstants.ONE, TestConstants.ONE, TestConstants.CLIENT))
                .thenReturn(expectedOrganization);
        when(countyRepository.findCountyList(Constants.EMPTY, TestConstants.ONE, pageable))
                .thenReturn(pages);
        when(countyRepository.findCountyList(formattedSearchTerm, TestConstants.ONE, pageable))
                .thenReturn(pages);
        when(modelMapper.map(pages.stream().toList(), new TypeToken<List<CountyDTO>>() {
        }.getType()))
                .thenReturn(List.of(countyDTOs));

        //then
        ResponseListDTO<CountyDTO> actualCounties = countyService.getCounties(searchRequestDTO);
        assertEquals(Constants.TWO, actualCounties.getTotalCount());
        assertNotNull(actualCounties);
        assertEquals(List.of(countyDTOs), actualCounties.getData());
        TestCommonMethods.cleanUp();
    }

    @Test
    void testGetCountyList() {
        String searchTerm = "test";
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDto(searchTerm, Constants.ZERO,
                TestConstants.TEN);
        searchRequestDTO.setTenantId(TestConstants.ONE);
        ResponseListDTO responseListDTO = new ResponseListDTO();
        Organization organization = TestDataProvider.getOrganization();
        ResponseEntity<Organization> expectedOrganization = new ResponseEntity<>(organization, HttpStatus.OK);
        Page<County> counties = new PageImpl<>(TestDataProvider.getCounties());
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN);
        List<Map<String, Object>> healthFacilityCount = List.of(Map.of(TestConstants.STRING_ONE, Constants.ONE,
                Constants.STRING_TWO, Constants.ONE));
        List<Map<String, Object>> subCountyCount = (List.of(Map.of(TestConstants.STRING_ONE, Constants.ONE,
                Constants.STRING_TWO, Constants.ONE)));
        CountyListDTO countyListDTO = TestDataProvider.getCountyListDTO(TestConstants.ONE,
                "test", Constants.THREE);
        countyListDTO.setHealthFacilityCount(Constants.ONE);
        countyListDTO.setSubCountyCount(Constants.ONE);
        CountyListDTO secondCountyListDTO = TestDataProvider.getCountyListDTO(TestConstants.ONE,
                "test", Constants.THREE);
        secondCountyListDTO.setHealthFacilityCount(Constants.ONE);
        secondCountyListDTO.setSubCountyCount(Constants.ONE);
        List<CountyListDTO> countyListDTOS = new ArrayList<>();
        countyListDTOS.add(countyListDTO);
        countyListDTOS.add(secondCountyListDTO);
        List<Long> countyIds = List.of(TestConstants.ONE, TestConstants.TWO);

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(userApiInterface.getOrganizationById(TestConstants.TEST_TOKEN, TestConstants.ONE, TestConstants.ONE, TestConstants.CLIENT))
                .thenReturn(expectedOrganization);
        when(countyRepository.findCountyList(searchTerm, TestConstants.ONE, pageable)).thenReturn(counties);
        when(countyRepository.findCountyList(Constants.EMPTY, TestConstants.ONE, pageable)).thenReturn(counties);
        responseListDTO.setTotalCount(counties.getTotalElements());
        when(healthFacilityService.getCountByCountyIds(countyIds)).thenReturn(healthFacilityCount);
        when(subCountyService.getSubCountyCountByCountyIds(countyIds, Constants.BOOLEAN_TRUE))
                .thenReturn(subCountyCount);

        //then
        ResponseListDTO actualCounties = countyService.getCountyList(searchRequestDTO);
        TestCommonMethods.cleanUp();
        assertEquals(Constants.TWO, actualCounties.getTotalCount());
    }

    @Test
    void testGetCountyDetails() {
        //given
        String searchTerm = "test";
        List<User> users = List.of(TestDataProvider.getUser());
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDto(searchTerm, Constants.ZERO,
                TestConstants.TEN);
        searchRequestDTO.setTenantId(TestConstants.ONE);
        searchRequestDTO.setId(TestConstants.ONE);
        County county = TestDataProvider.getCounty();
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();

        //when
        when(countyRepository.findByIdAndTenantIdAndIsActiveAndIsDeleted(searchRequestDTO.getId(),
                searchRequestDTO.getTenantId(), true, false)).thenReturn(county);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(county, CountyDTO.class)).thenReturn(new CountyDTO());
        when(userApiInterface.getUsersByTenantIds(TestConstants.TEST_TOKEN, TestConstants.CLIENT, searchRequestDTO)).thenReturn(
                List.of(new UserResponseDTO()));

        //then
        CountyDTO actualCountyDTO = countyService.getCountyDetails(searchRequestDTO);
        assertEquals(Constants.ONE, actualCountyDTO.getUsers().size());
        TestCommonMethods.cleanUp();
    }

    @Test
    void testUpdateCounty() {
        //given
        CountyRequestDTO countyRequestDTO = TestDataProvider.getCountyRequestDTO();
        countyRequestDTO.setId(1L);
        County county = new County();
        county.setName("test");
        Organization organization = TestDataProvider.getOrganization();
        organization.setId(countyRequestDTO.getTenantId());
        organization.setName(countyRequestDTO.getName());

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(countyRequestDTO, County.class)).thenReturn(county);
        doNothing().when(userApiInterface).updateOrganization(TestConstants.TEST_TOKEN, TestConstants.ONE,
                new OrganizationDTO(), TestConstants.CLIENT);
        when(countyRepository.findByIdAndIsDeleted(countyRequestDTO.getId(), false)).thenReturn(county);
        when(countyRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(countyRequestDTO.getName(),
                countyRequestDTO.getId())).thenReturn(false);
        when(countyRepository.save(county)).thenReturn(county);

        //then
        County actualCounty = countyService.updateCounty(countyRequestDTO);
        TestCommonMethods.cleanUp();
        assertEquals(county.getId(), actualCounty.getId());
    }

    @Test
    void activateOrDeactivateCounty() {
        //given
        CountyRequestDTO countyRequestDTO = TestDataProvider.getCountyRequestDTO();
        countyRequestDTO.setId(1L);
        countyRequestDTO.setIsActive(false);
        County county = new County();
        county.setName("test");
        county.setId(1L);
        List<Long> tenantIds = List.of(1L,1L,1L);
        List<HealthFacility> healthFacilities = new ArrayList<>();
        healthFacilities.add(TestDataProvider.getHealthFacility());
        List<String> healthFacilityFhirIds = List.of("1");


        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(countyRepository.findByTenantIdAndIsDeletedFalseAndIsActive(countyRequestDTO.getTenantId(),
                !countyRequestDTO.getIsActive())).thenReturn(county);
        when(countyRepository.save(county)).thenReturn(county);
        when(subCountyService.activateOrDeactivateSubCounties(null, county.getId(),
                countyRequestDTO.getIsActive())).thenReturn(tenantIds);
        when(healthFacilityService.activateOrDeactivateHealthFacility(null, county.getId(), null,
                countyRequestDTO.getIsActive())).thenReturn(healthFacilities);
        doNothing().when(userApiInterface).activateOrDeactivateOrg(TestConstants.TEST_TOKEN, TestConstants.ONE,
                tenantIds, countyRequestDTO.getIsActive(), healthFacilityFhirIds, TestConstants.CLIENT);
        doNothing().when(userApiInterface).activateOrDeactivateUser(TestConstants.TEST_TOKEN, TestConstants.ONE,
                tenantIds, countyRequestDTO.getIsActive(), TestConstants.CLIENT);

        //then
        Boolean isActivatedOrDeactivated = countyService.activateOrDeactivateCounty(countyRequestDTO);
        TestCommonMethods.cleanUp();
        assertNotNull(isActivatedOrDeactivated);
        assertTrue(isActivatedOrDeactivated);
    }

    @Test
    void testGetDeactivatedCounties() {
        //given
        String searchTerm = "test";
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDto(searchTerm, Constants.ZERO,
                TestConstants.TEN);
        Page<County> pages = new PageImpl<>(TestDataProvider.getCounties());
        List<CountyDTO> countyDTOs = pages.stream().map(page -> modelMapper.map(page, CountyDTO.class)).toList();
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN, (Constants.BOOLEAN_FALSE ?
                Sort.by(Constants.UPDATED_AT)
                        .ascending() : Sort.by(Constants.UPDATED_AT).descending()));

        //When
        when(countyRepository.getDeactivatedCounties(searchTerm, null, pageable)).thenReturn(pages);

        //Then
        ResponseListDTO<CountyDTO> actualCountyDTOs = countyService.getDeactivatedCounties(searchRequestDTO);
        assertEquals(Constants.TWO, actualCountyDTOs.getTotalCount());
    }
}

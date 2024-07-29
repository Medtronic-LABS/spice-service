package com.mdtlabs.coreplatform.adminservice.service;


import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.common.TestCommonMethods;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyRequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.HealthFacilityServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.SubCountyServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OrganizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;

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
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class SubCountyServiceTest {
    
    @InjectMocks
    SubCountyServiceImpl subCountyService;

    @Mock
    private UserServiceApiInterface userApiInterface;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private SubCountyRepository subCountyRepository;

    @Mock
    private HealthFacilityServiceImpl healthFacilityService;

    @Mock
    private RedisTemplate<String, Map<String, List<String>>> redisTemplate;

    @Test
    void testAllGetSubCounties() {
        //given
        String searchTerm = "test";
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDto(searchTerm, Constants.ZERO,
                TestConstants.TEN);
        String formattedSearchTerm = "test".strip();
        searchRequestDTO.setTenantId(TestConstants.ONE);
        ResponseListDTO responseListDTO = new ResponseListDTO();
        Organization organization = TestDataProvider.getOrganization();
        organization.setFormName(Constants.COUNTRY);
        ResponseEntity<Organization> expectedOrganization = new ResponseEntity<>(organization, HttpStatus.OK);
        Page<Map<String, Object>> subCounties = new PageImpl<>(TestDataProvider.getSubCounties());
        responseListDTO.setTotalCount(subCounties.getTotalElements());
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN, Sort.by(Constants.UPDATED_AT).descending());

        List<Long> subCountyIds = List.of(TestConstants.ONE, TestConstants.TWO);
        List<Map<String, Object>> sitesCount = List.of(Map.of(TestConstants.STRING_ONE, Constants.ONE,
                Constants.STRING_TWO, Constants.ONE));
        List<SubCountyDTO> subCountyDTOs = TestDataProvider.getSubCountyDTOs();

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidation(searchTerm);
        when(userApiInterface.getOrganizationById(TestConstants.TEST_TOKEN, TestConstants.ONE, TestConstants.ONE, TestConstants.CLIENT))
                .thenReturn(expectedOrganization);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(subCountyDTOs.stream().toList(), new TypeToken<List<SubCountyDTO>>() {
        }.getType())).thenReturn(subCountyDTOs);
        when(subCountyRepository.getSubCounties(formattedSearchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(subCounties);
        when(subCountyRepository.getSubCounties(searchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(subCounties);

        //then
        ResponseListDTO actualSubCounties = subCountyService.getAllSubCounties(searchRequestDTO);
        TestCommonMethods.cleanUp();
        assertNotNull(actualSubCounties);
        assertEquals(Constants.TWO, actualSubCounties.getTotalCount());
    }

    @Test
    void testGetSubCounties() {
        //given
        String searchTerm = "test";
        SubCountyRequestDTO requestDTO = new SubCountyRequestDTO();
        requestDTO.setLimit(Constants.NUMBER_TEN);
        requestDTO.setSkip(Constants.ZERO);
        requestDTO.setSearchTerm(searchTerm);
        requestDTO.setTenantId(TestConstants.ONE);
        String formattedSearchTerm = "test".replaceAll(Constants.SEARCH_TERM, Constants.EMPTY);
        ResponseListDTO responseListDTO = new ResponseListDTO();
        Organization organization = TestDataProvider.getOrganization();
        organization.setFormName(Constants.COUNTRY);
        ResponseEntity<Organization> expectedOrganization = new ResponseEntity<>(organization, HttpStatus.OK);
        Page<SubCounty> subCounties = new PageImpl<>(TestDataProvider.getSubCountyList());
        responseListDTO.setTotalCount(subCounties.getTotalElements());
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN);

        List<Long> subCountyIds = List.of(TestConstants.ONE, TestConstants.TWO);
        List<Map<String, Object>> healthFacilityCount = List.of(Map.of(TestConstants.STRING_ONE, Constants.ONE,
                Constants.STRING_TWO, Constants.ONE));

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(userApiInterface.getOrganizationById(TestConstants.TEST_TOKEN, TestConstants.ONE, TestConstants.ONE, TestConstants.CLIENT))
                .thenReturn(expectedOrganization);
        when(subCountyRepository.findSubCounties(formattedSearchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(subCounties);
        when(subCountyRepository.findSubCounties(searchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(subCounties);
        when(healthFacilityService.getHealthFacilityCountBySubCountyIds(subCountyIds, Boolean.TRUE)).thenReturn(healthFacilityCount);

        //then
        ResponseListDTO actualSubCounty = subCountyService.getSubCountyList(requestDTO);
        TestCommonMethods.cleanUp();
        assertNotNull(actualSubCounty);
        assertEquals(Constants.TWO, actualSubCounty.getTotalCount());
    }

    @Test
    void testUpdateSubCounty() {
        //given
        SubCounty subCounty = TestDataProvider.getSubCounty();
        subCounty.setId(TestConstants.ONE);
        subCounty.setName(TestConstants.TEST_NAME);
        TestCommonMethods.init();

        //when
        TestCommonMethods.getStaticMock();
        when(subCountyRepository
                .findByIdAndIsDeletedFalseAndIsActive(subCounty.getId(), Constants.BOOLEAN_TRUE)).thenReturn(subCounty);
        when(subCountyRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(subCounty.getName(), subCounty.getId())).thenReturn(Boolean.FALSE);
        doNothing().when(userApiInterface).updateOrganization(TestConstants.TEST_TOKEN, TestConstants.ONE,
                new OrganizationDTO(), TestConstants.CLIENT);
        when(subCountyRepository.save(subCounty)).thenReturn(subCounty);

        //then
        SubCounty actualSubCounty = subCountyService.updateSubCounty(subCounty);
        TestCommonMethods.cleanUp();
        assertNotNull(subCounty);
        assertEquals(subCounty, actualSubCounty);
        assertEquals(TestConstants.TEST_NAME, actualSubCounty.getName());
    }

    @Test
    void testCreateSubCounty() {
        //given
        SubCounty subCounty = TestDataProvider.getSubCounty();
        subCounty.setId(TestConstants.ONE);
        subCounty.setName(TestConstants.TEST_NAME);

        //when
        when(subCountyRepository
                .findByNameIgnoreCaseAndIsDeletedFalse(subCounty.getName().strip())).thenReturn(null);
        when(subCountyRepository.save(subCounty)).thenReturn(subCounty);
        when(redisTemplate.delete(Constants.ORGANIZATION_REDIS_KEY)).thenReturn(Boolean.TRUE);

        //then
        SubCounty actualSubCounty = subCountyService.createSubCounty(subCounty);
        assertNotNull(subCounty);
        assertEquals(subCounty, actualSubCounty);
        assertEquals(TestConstants.TEST_NAME, actualSubCounty.getName());

    }

    @Test
    void testGetOperatingUnitDetails() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        SubCountyDTO subCountyDTO = TestDataProvider.getSubCountyDTOs().getFirst();
        Map<String, Object> mockedSubCounty = TestDataProvider.getSubCounties().getFirst();

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(subCountyRepository.getSubCountyDetails(searchRequestDTO.getId())).thenReturn(mockedSubCounty);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(mockedSubCounty, SubCountyDTO.class)).thenReturn(subCountyDTO);
        when(userApiInterface.getUsersByTenantIds(TestConstants.TEST_TOKEN, TestConstants.CLIENT, searchRequestDTO)).thenReturn(
                List.of(new UserResponseDTO()));

        //then
        SubCountyDTO actualSubCountyDetails = subCountyService.getSubCountyDetails(searchRequestDTO);
        assertNotNull(actualSubCountyDetails);
    }
}

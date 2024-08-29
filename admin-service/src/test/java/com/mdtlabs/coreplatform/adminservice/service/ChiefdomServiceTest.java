package com.mdtlabs.coreplatform.adminservice.service;


import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.common.TestCommonMethods;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomRequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.HealthFacilityServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.ChiefdomServiceImpl;
import com.mdtlabs.coreplatform.adminservice.service.impl.VillageServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OrganizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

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
public class ChiefdomServiceTest {
    
    @InjectMocks
    ChiefdomServiceImpl chiefdomService;

    @Mock
    private UserServiceApiInterface userApiInterface;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private HealthFacilityServiceImpl healthFacilityService;

    @Mock
    private RedisTemplate<String, Map<String, List<String>>> redisTemplate;

    @Mock
    private VillageServiceImpl villageService;

    @Test
    void testAllGetChiefdoms() {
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
        Page<Map<String, Object>> chiefdoms = new PageImpl<>(TestDataProvider.getChiefdoms());
        responseListDTO.setTotalCount(chiefdoms.getTotalElements());
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN, Sort.by(Constants.UPDATED_AT).descending());

        List<Long> chiefdomIds = List.of(TestConstants.ONE, TestConstants.TWO);
        List<Map<String, Object>> sitesCount = List.of(Map.of(TestConstants.STRING_ONE, Constants.ONE,
                Constants.STRING_TWO, Constants.ONE));
        List<ChiefdomDTO> chiefdomDTOs = TestDataProvider.getChiefdomDTOs();

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidation(searchTerm);
        when(userApiInterface.getOrganizationById(TestConstants.TEST_TOKEN, TestConstants.ONE, TestConstants.ONE, TestConstants.CLIENT))
                .thenReturn(expectedOrganization);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(chiefdomDTOs.stream().toList(), new TypeToken<List<ChiefdomDTO>>() {
        }.getType())).thenReturn(chiefdomDTOs);
        when(chiefdomRepository.getChiefdoms(formattedSearchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(chiefdoms);
        when(chiefdomRepository.getChiefdoms(searchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(chiefdoms);

        //then
        ResponseListDTO actualChiefdoms = chiefdomService.getAllChiefdoms(searchRequestDTO);
        TestCommonMethods.cleanUp();
        assertNotNull(actualChiefdoms);
        assertEquals(Constants.TWO, actualChiefdoms.getTotalCount());
    }

    @Test
    void testGetChiefdoms() {
        //given
        String searchTerm = "test";
        ChiefdomRequestDTO requestDTO = new ChiefdomRequestDTO();
        requestDTO.setLimit(Constants.NUMBER_TEN);
        requestDTO.setSkip(Constants.ZERO);
        requestDTO.setSearchTerm(searchTerm);
        requestDTO.setTenantId(TestConstants.ONE);
        String formattedSearchTerm = "test".replaceAll(Constants.SEARCH_TERM, Constants.EMPTY);
        ResponseListDTO responseListDTO = new ResponseListDTO();
        Organization organization = TestDataProvider.getOrganization();
        organization.setFormName(Constants.COUNTRY);
        ResponseEntity<Organization> expectedOrganization = new ResponseEntity<>(organization, HttpStatus.OK);
        Page<Chiefdom> chiefdoms = new PageImpl<>(TestDataProvider.getChiefdomList());
        responseListDTO.setTotalCount(chiefdoms.getTotalElements());
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN);

        List<Long> chiefdomIds = List.of(TestConstants.ONE, TestConstants.TWO);
        List<Map<String, Object>> healthFacilityCount = List.of(Map.of(TestConstants.STRING_ONE, Constants.ONE,
                Constants.STRING_TWO, Constants.ONE));

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(userApiInterface.getOrganizationById(TestConstants.TEST_TOKEN, TestConstants.ONE, TestConstants.ONE, TestConstants.CLIENT))
                .thenReturn(expectedOrganization);
        when(chiefdomRepository.findChiefdoms(formattedSearchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(chiefdoms);
        when(chiefdomRepository.findChiefdoms(searchTerm, TestConstants.ONE, null, pageable))
                .thenReturn(chiefdoms);
        when(healthFacilityService.getHealthFacilityCountByChiefdomIds(chiefdomIds, Boolean.TRUE)).thenReturn(healthFacilityCount);

        //then
        ResponseListDTO actualChiefdom = chiefdomService.getChiefdomList(requestDTO);
        TestCommonMethods.cleanUp();
        assertNotNull(actualChiefdom);
        assertEquals(Constants.TWO, actualChiefdom.getTotalCount());
    }

    @Test
    void testUpdateChiefdom() {
        //given
        Chiefdom chiefdom = TestDataProvider.getChiefdom();
        chiefdom.setId(TestConstants.ONE);
        chiefdom.setName(TestConstants.TEST_NAME);
        TestCommonMethods.init();

        //when
        TestCommonMethods.getStaticMock();
        when(chiefdomRepository
                .findByIdAndIsDeletedFalseAndIsActive(chiefdom.getId(), Constants.BOOLEAN_TRUE)).thenReturn(chiefdom);
        when(chiefdomRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(chiefdom.getName(), chiefdom.getId())).thenReturn(Boolean.FALSE);
        doNothing().when(userApiInterface).updateOrganization(TestConstants.TEST_TOKEN, TestConstants.ONE,
                new OrganizationDTO(), TestConstants.CLIENT);
        when(chiefdomRepository.save(chiefdom)).thenReturn(chiefdom);

        //then
        Chiefdom actualChiefdom = chiefdomService.updateChiefdom(chiefdom);
        TestCommonMethods.cleanUp();
        assertNotNull(chiefdom);
        assertEquals(chiefdom, actualChiefdom);
        assertEquals(TestConstants.TEST_NAME, actualChiefdom.getName());
    }

    @Test
    void testCreateChiefdom() {
        //given
        Chiefdom chiefdom = TestDataProvider.getChiefdom();
        chiefdom.setId(TestConstants.ONE);
        chiefdom.setName(TestConstants.TEST_NAME);
        List<Village> villages = List.of(TestDataProvider.getVillage());

        //when
        when(chiefdomRepository
                .findByNameIgnoreCaseAndIsDeletedFalse(chiefdom.getName().strip())).thenReturn(null);
        when(chiefdomRepository.save(chiefdom)).thenReturn(chiefdom);
        when(redisTemplate.delete(Constants.ORGANIZATION_REDIS_KEY)).thenReturn(Boolean.TRUE);
        doNothing().when(villageService).addVillagesToChiefdom(chiefdom, villages);

        //then
        Chiefdom actualChiefdom = chiefdomService.createChiefdom(chiefdom, villages);
        assertNotNull(chiefdom);
        assertEquals(chiefdom, actualChiefdom);
        assertEquals(TestConstants.TEST_NAME, actualChiefdom.getName());

    }

    @Test
    void testGetOperatingUnitDetails() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        ChiefdomDTO chiefdomDTO = TestDataProvider.getChiefdomDTOs().getFirst();
        Map<String, Object> mockedChiefdom = TestDataProvider.getChiefdoms().getFirst();

        //when
        TestCommonMethods.init();
        TestCommonMethods.getStaticMock();
        when(chiefdomRepository.getChiefdomDetails(searchRequestDTO.getId())).thenReturn(mockedChiefdom);
        when(modelMapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(modelMapper.map(mockedChiefdom, ChiefdomDTO.class)).thenReturn(chiefdomDTO);
        when(userApiInterface.getUsersByTenantIds(TestConstants.TEST_TOKEN, TestConstants.CLIENT, searchRequestDTO)).thenReturn(
                List.of(new UserResponseDTO()));

        //then
        ChiefdomDTO actualChiefdomDetails = chiefdomService.getChiefdomDetails(searchRequestDTO);
        assertNotNull(actualChiefdomDetails);
    }
}

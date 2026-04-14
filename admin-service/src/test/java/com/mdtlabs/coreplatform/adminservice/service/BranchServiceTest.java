package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.mdtlabs.coreplatform.adminservice.common.TestCommonMethods;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchByRegionRequest;
import com.mdtlabs.coreplatform.adminservice.repository.BranchRepository;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserBranchRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.BranchServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchListRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Branch;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BranchServiceTest {

    @InjectMocks
    BranchServiceImpl branchService;

    @Mock
    BranchRepository branchRepository;

    @Mock
    UserBranchRepository userBranchRepository;

    @Mock
    DistrictRepository districtRepository;

    @Mock
    ChiefdomRepository chiefdomRepository;

    @Mock
    VillageRepository villageRepository;

    @Spy
    ModelMapper modelMapper = new ModelMapper();

    @BeforeEach
    void setUp() {
        TestCommonMethods.init();
    }

    @AfterEach
    void tearDown() {
        TestCommonMethods.cleanUp();
    }

    @Test
    void testCreateBranch() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        Branch branch = TestDataProvider.getBranch();
        BranchDTO expectedDto = TestDataProvider.getBranchDTO();

        TestCommonMethods.getStaticMock();

        when(branchRepository.existsByCodeIgnoreCaseAndIsDeletedFalse(anyString())).thenReturn(false);
        when(branchRepository.save(any(Branch.class))).thenAnswer(inv -> {
            Branch b = inv.getArgument(0);
            b.setId(1L);
            return b;
        });
        District district = new District();
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        BranchDTO result = branchService.createBranch(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("BR001", result.getCode());
    }

    @Test
    void testCreateBranch_NullRequest_ThrowsBadRequestException() {
        assertThrows(BadRequestException.class, () -> branchService.createBranch(null));
    }

    @Test
    void testCreateBranch_MissingChiefdomId_ThrowsBadRequestException() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        request.setChiefdomId(null);
        assertThrows(BadRequestException.class, () -> branchService.createBranch(request));
    }

    @Test
    void testCreateBranch_DuplicateCode_ThrowsDataConflictException() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        TestCommonMethods.getStaticMock();
        when(branchRepository.existsByCodeIgnoreCaseAndIsDeletedFalse(anyString())).thenReturn(true);

        assertThrows(DataConflictException.class, () -> branchService.createBranch(request));
    }

    @Test
    void testUpdateBranch() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        request.setId(1L);
        Branch existing = TestDataProvider.getBranch();
        BranchDTO expectedDto = TestDataProvider.getBranchDTO();

        TestCommonMethods.getStaticMock();

        when(branchRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(existing);
        when(branchRepository.existsByCodeIgnoreCaseAndIsDeletedFalseAndIdNot(anyString(),  anyLong())).thenReturn(false);
        when(branchRepository.save(any(Branch.class))).thenReturn(existing);
        District district = new District();
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        BranchDTO result = branchService.updateBranch(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void testUpdateBranch_NotFound_ThrowsDataNotFoundException() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        request.setId(99L);
        TestCommonMethods.getStaticMock();
        when(branchRepository.findByIdAndIsDeletedFalse(99L)).thenReturn(null);

        assertThrows(DataNotFoundException.class, () -> branchService.updateBranch(request));
    }

    @Test
    void testGetBranchById() {
        Branch branch = TestDataProvider.getBranch();
        District district = new District();
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setName("Chiefdom");

        TestCommonMethods.getStaticMock();

        when(branchRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(branch);
        doReturn(Optional.of(district)).when(districtRepository).findById(1L);
        doReturn(Optional.of(chiefdom)).when(chiefdomRepository).findById(1L);

        BranchResponseDTO result = branchService.getBranchById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void testGetBranchById_NotFound_ThrowsDataNotFoundException() {
        TestCommonMethods.getStaticMock();
        when(branchRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(null);

        assertThrows(DataNotFoundException.class, () -> branchService.getBranchById(1L));
    }

    @Test
    void testGetBranchById_NullId_ThrowsBadRequestException() {
        TestCommonMethods.getStaticMock();
        assertThrows(BadRequestException.class, () -> branchService.getBranchById(null));
    }

    @Test
    void testGetBranchList() {
        BranchListRequestDTO request = TestDataProvider.getBranchListRequestDto("test", Constants.ZERO, TestConstants.TEN);
//        request.setTenantId(TestConstants.ONE);
        List<Branch> branches = List.of(TestDataProvider.getBranch());
        Page<Branch> page = new PageImpl<>(branches);

        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidation("test");

        when(branchRepository.findBranchList(eq("test"),  any(Pageable.class))).thenReturn(page);
        District district = new District();
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        ResponseListDTO<BranchResponseDTO> result = branchService.getBranchList(request);

        assertNotNull(result);
        assertEquals(1L, result.getTotalCount());
        assertNotNull(result.getData());
        assertEquals(1, result.getData().size());
    }

    @Test
    void testGetBranchList_NullRequest_ReturnsEmptyResponse() {
        ResponseListDTO<BranchResponseDTO> result = branchService.getBranchList(null);
        assertNotNull(result);
        assertEquals(0L, result.getTotalCount());
        assertNotNull(result.getData());
        assertEquals(0, result.getData().size());
    }

    @Test
    void testGetBranchList_InvalidSearchTerm_ReturnsEmptyResponse() {
        BranchListRequestDTO request = TestDataProvider.getBranchListRequestDto("invalid<>term", Constants.ZERO, TestConstants.TEN);
        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidationFalse("invalid<>term"); // invalid so returns empty

        ResponseListDTO<BranchResponseDTO> result = branchService.getBranchList(request);

        assertNotNull(result);
        assertEquals(0L, result.getTotalCount());
        assertNotNull(result.getData());
        assertTrue(result.getData().isEmpty());
    }

    @Test
    void testGetBranchList_EmptyPage_ReturnsZeroCount() {
        BranchListRequestDTO request = TestDataProvider.getBranchListRequestDto("test", Constants.ZERO, TestConstants.TEN);
        Page<Branch> emptyPage = new PageImpl<>(List.of());

        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidation("test");
        when(branchRepository.findBranchList(eq("test"), any(Pageable.class))).thenReturn(emptyPage);

        ResponseListDTO<BranchResponseDTO> result = branchService.getBranchList(request);

        assertNotNull(result);
        assertEquals(0L, result.getTotalCount());
        assertNotNull(result.getData());
        assertTrue(result.getData().isEmpty());
    }

    @Test
    void testGetBranchList_withFilters_callsFindBranchListWithFilters() {
        BranchListRequestDTO request = TestDataProvider.getBranchListRequestDto("test", Constants.ZERO, TestConstants.TEN);
//        request.setTenantId(TestConstants.ONE);
        request.setCountryId(1L);
        request.setDistrictIds(List.of(10L, 20L));
        request.setChiefdomIds(List.of(100L));
        List<Branch> branches = List.of(TestDataProvider.getBranch());
        Page<Branch> page = new PageImpl<>(branches);

        TestCommonMethods.getStaticMock();
        TestCommonMethods.getStaticMockValidation("test");

        when(branchRepository.findBranchListWithFilters(eq("test"), eq(1L), eq(List.of(10L, 20L)), eq(List.of(100L)), any(Pageable.class)))
                .thenReturn(page);
        District district = new District();
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        ResponseListDTO<BranchResponseDTO> result = branchService.getBranchList(request);

        assertNotNull(result);
        assertEquals(1L, result.getTotalCount());
        assertNotNull(result.getData());
        assertEquals(1, result.getData().size());
        verify(branchRepository).findBranchListWithFilters(eq("test"), eq(1L), eq(List.of(10L, 20L)), eq(List.of(100L)), any(Pageable.class));
    }

    @Test
    void testGetBranchesByUser_ReturnsEmptyWhenUserContextNotSet() {
        TestCommonMethods.getStaticMock();
        // UserContextHolder.getUserDto() not mocked -> null -> service returns empty list
        List<BranchResponseDTO> result = branchService.getBranchesByUser();
        assertNotNull(result);
        assertEquals(0, result.size());
    }

    @Test
    void testGetBranchesByUser_BranchIdsNull_ReturnsEmptyList() {
        TestCommonMethods.getStaticMockWithUserContext();
        when(userBranchRepository.findBranchIdsByUserId(eq(TestConstants.ONE))).thenReturn(null);

        List<BranchResponseDTO> result = branchService.getBranchesByUser();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByUser_BranchIdsEmpty_ReturnsEmptyList() {
        TestCommonMethods.getStaticMockWithUserContext();
        when(userBranchRepository.findBranchIdsByUserId(eq(TestConstants.ONE))).thenReturn(List.of());

        List<BranchResponseDTO> result = branchService.getBranchesByUser();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByUser_ReturnsBranchesWhenUserHasAssignments() {
        TestCommonMethods.getStaticMockWithUserContext();
        List<Long> branchIds = List.of(1L);
        List<Branch> branches = List.of(TestDataProvider.getBranch());

        when(userBranchRepository.findBranchIdsByUserId(eq(TestConstants.ONE)))
                .thenReturn(branchIds);
        when(branchRepository.findByIdInAndIsDeletedFalseOrderByNameAsc(anySet()))
                .thenReturn(branches);

        District district = new District();
        district.setId(1L);
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(1L);
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        List<BranchResponseDTO> result = branchService.getBranchesByUser();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(TestConstants.ONE, result.get(0).getId());
        assertEquals("Test Branch", result.get(0).getName());
        assertNotNull(result.get(0).getDistrict());
        assertEquals("District", result.get(0).getDistrict().getName());
        assertNotNull(result.get(0).getChiefdom());
        assertEquals("Chiefdom", result.get(0).getChiefdom().getName());
    }

    @Test
    void testDeleteBranch() {
        Branch branch = TestDataProvider.getBranch();
        TestCommonMethods.getStaticMock();
        when(branchRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(branch);
        when(branchRepository.save(any(Branch.class))).thenReturn(branch);

        branchService.deleteBranch(1L);
    }

    @Test
    void testDeleteBranch_NotFound_ThrowsDataNotFoundException() {
        TestCommonMethods.getStaticMock();
        when(branchRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(null);

        assertThrows(DataNotFoundException.class, () -> branchService.deleteBranch(1L));
    }

    @Test
    void testDeleteBranch_NullId_ThrowsBadRequestException() {
        TestCommonMethods.getStaticMock();
        assertThrows(BadRequestException.class, () -> branchService.deleteBranch(null));
    }

    @Test
    void testUpdateBranch_NullId_ThrowsBadRequestException() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        request.setId(null);
        TestCommonMethods.getStaticMock();
        assertThrows(BadRequestException.class, () -> branchService.updateBranch(request));
    }

    @Test
    void testGetBranchesByRegionFilters_NullRequest_ReturnsEmptyList() {
        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(null);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByRegionFilters_NoFilters_ReturnsEmptyList() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(null);
        request.setDistrictIds(null);
        request.setChiefdomIds(null);

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByRegionFilters_OnlyDistrictIds_ReturnsBranches() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of());
        request.setDistrictIds(List.of(20L));
        request.setChiefdomIds(List.of());

        List<Branch> branches = List.of(TestDataProvider.getBranch());
        Page<Branch> page = new PageImpl<>(branches);
        TestCommonMethods.getStaticMock();

        when(branchRepository.findBranchListWithFilters(
                eq(""),
                eq(null),
                eq(List.of(20L)),
                eq(null),
                any(Pageable.class))
        ).thenReturn(page);

        District district = new District();
        district.setId(1L);
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(1L);
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void testGetBranchesByRegionFilters_NoVillagesFound_ReturnsEmptyList() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L, 2L));

        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true))
                .thenReturn(List.of());

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByRegionFilters_VillagesWithoutChiefdoms_ReturnEmptyList() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L));

        Village village = new Village();
        village.setId(1L);
        village.setChiefdomId(null);

        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L), false, true))
                .thenReturn(List.of(village));

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByRegionFilters_NoBranchesForChiefdoms_ReturnEmptyList() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L));

        Village village = new Village();
        village.setId(1L);
        village.setChiefdomId(10L);

        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L), false, true))
                .thenReturn(List.of(village));

        Page<Branch> emptyPage = new PageImpl<>(List.of());
        when(branchRepository.findBranchListWithFilters(
                eq(""),
                eq(null),
                eq(null),
                eq(List.of(10L)),
                any(Pageable.class))
        ).thenReturn(emptyPage);

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetBranchesByRegionFilters_ReturnsBranchesForChiefdoms() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L, 2L));

        Village village1 = new Village();
        village1.setId(1L);
        village1.setChiefdomId(10L);
        Village village2 = new Village();
        village2.setId(2L);
        village2.setChiefdomId(11L);

        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true))
                .thenReturn(List.of(village1, village2));

        List<Branch> branches = List.of(TestDataProvider.getBranch());
        Page<Branch> page = new PageImpl<>(branches);

        TestCommonMethods.getStaticMock();

        when(branchRepository.findBranchListWithFilters(
                eq(""),
                eq(null),
                eq(null),
                argThat(list -> list != null && list.size() == 2 && list.containsAll(List.of(10L, 11L))),
                any(Pageable.class))
        ).thenReturn(page);

        District district = new District();
        district.setId(1L);
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(1L);
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(TestConstants.ONE, result.get(0).getId());
    }

    @Test
    void testGetBranchesByRegionFilters_PrioritizesUnionIdsWhenAllFiltersProvided() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L));
        request.setChiefdomIds(List.of(12L));
        request.setDistrictIds(List.of(20L));

        Village village = new Village();
        village.setId(1L);
        village.setChiefdomId(10L);
        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L), false, true))
                .thenReturn(List.of(village));

        List<Branch> branches = List.of(TestDataProvider.getBranch());
        Page<Branch> page = new PageImpl<>(branches);
        TestCommonMethods.getStaticMock();

        when(branchRepository.findBranchListWithFilters(
                eq(""),
                eq(null),
                eq(null),
                eq(List.of(10L)),
                any(Pageable.class))
        ).thenReturn(page);

        District district = new District();
        district.setId(1L);
        district.setName("District");
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(1L);
        chiefdom.setName("Chiefdom");
        when(districtRepository.findById(1L)).thenReturn(Optional.of(district));
        when(chiefdomRepository.findById(1L)).thenReturn(Optional.of(chiefdom));

        List<BranchResponseDTO> result = branchService.getBranchesByRegionFilters(request);

        assertNotNull(result);
        assertEquals(1, result.size());
    }
}

package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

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
import org.springframework.data.domain.Pageable;

import com.mdtlabs.coreplatform.adminservice.model.dto.BranchByRegionRequest;
import com.mdtlabs.coreplatform.adminservice.repository.BranchRepository;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserBranchRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.service.impl.BranchServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchListRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Branch;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchResponseDTO;

/**
 * UHIS-3796: Branch list, get, create, update and delete are limited to the caller's geo scope. The location
 * checks themselves live in {@link GeoScopeService} (tested in GeoScopeServiceTest); these tests check that every
 * Branch operation applies them, and that list filters are narrowed to the scope.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BranchServiceScopeTest {

    @InjectMocks
    private BranchServiceImpl branchService;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private UserBranchRepository userBranchRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private VillageRepository villageRepository;

    @Spy
    private ModelMapper modelMapper = new ModelMapper();

    private static Branch branch(Long id, Long districtId, Long chiefdomId) {
        Branch branch = new Branch();
        branch.setId(id);
        branch.setName("Branch " + id);
        branch.setCode("B" + id);
        branch.setCurrentAccountCode("A" + id);
        branch.setDistrictId(districtId);
        branch.setChiefdomId(chiefdomId);
        return branch;
    }

    private static BranchRequestDTO request(Long id, Long districtId, Long chiefdomId) {
        BranchRequestDTO request = new BranchRequestDTO();
        request.setId(id);
        request.setName("Branch");
        request.setCode("B1");
        request.setCurrentAccountCode("A1");
        request.setDistrictId(districtId);
        request.setChiefdomId(chiefdomId);
        return request;
    }

    private static BranchListRequestDTO listRequest(List<Long> districtIds, List<Long> chiefdomIds) {
        BranchListRequestDTO request = new BranchListRequestDTO();
        request.setDistrictIds(districtIds);
        request.setChiefdomIds(chiefdomIds);
        return request;
    }

    private void stubFilteredList(List<Branch> branches) {
        Page<Branch> page = new PageImpl<>(branches);
        when(branchRepository.findBranchListWithFilters(anyString(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);
    }

    // ---- list ----

    @Test
    void list_districtScopedWithNoFilter_isLimitedToAssignedDistricts() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L, 3L)));
        stubFilteredList(List.of(branch(5L, 1L, 10L)));

        ResponseListDTO<BranchResponseDTO> response = branchService.getBranchList(listRequest(null, null));

        assertEquals(1L, response.getTotalCount());
        verify(branchRepository).findBranchListWithFilters(eq(""), isNull(), eq(List.of(1L, 3L)), isNull(),
                any(Pageable.class));
        verify(branchRepository, never()).findBranchList(anyString(), any(Pageable.class));
    }

    @Test
    void list_districtScoped_keepsOnlyRequestedDistrictsThatAreAssigned() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L, 3L)));
        stubFilteredList(List.of());

        branchService.getBranchList(listRequest(List.of(3L, 9L), null));

        verify(branchRepository).findBranchListWithFilters(eq(""), isNull(), eq(List.of(3L)), isNull(),
                any(Pageable.class));
    }

    @Test
    void list_districtScoped_withOnlyUnassignedDistrictsRequested_returnsNothing() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L)));

        ResponseListDTO<BranchResponseDTO> response = branchService.getBranchList(listRequest(List.of(9L), null));

        assertEquals(0L, response.getTotalCount());
        assertTrue(response.getData().isEmpty());
        verify(branchRepository, never()).findBranchListWithFilters(anyString(), any(), any(), any(), any(Pageable.class));
    }

    @Test
    void list_geoScopedWithNoAccess_returnsNothing() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of()));

        ResponseListDTO<BranchResponseDTO> response = branchService.getBranchList(listRequest(null, null));

        assertEquals(0L, response.getTotalCount());
        verify(branchRepository, never()).findBranchListWithFilters(anyString(), any(), any(), any(), any(Pageable.class));
        verify(branchRepository, never()).findBranchList(anyString(), any(Pageable.class));
    }

    @Test
    void list_chiefdomScoped_isLimitedToAssignedUpazilas() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.chiefdomScoped(List.of(10L), List.of(1L)));
        stubFilteredList(List.of());

        branchService.getBranchList(listRequest(null, List.of(10L, 11L)));

        verify(branchRepository).findBranchListWithFilters(eq(""), isNull(), isNull(), eq(List.of(10L)),
                any(Pageable.class));
    }

    @Test
    void list_unscopedWithNoFilter_isUnchanged() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.unrestricted());
        Page<Branch> page = new PageImpl<>(List.of());
        when(branchRepository.findBranchList(anyString(), any(Pageable.class))).thenReturn(page);

        branchService.getBranchList(listRequest(null, null));

        verify(branchRepository).findBranchList(eq(""), any(Pageable.class));
        verify(branchRepository, never()).findBranchListWithFilters(anyString(), any(), any(), any(), any(Pageable.class));
    }

    @Test
    void listByRegionFilters_districtScoped_addsTheAssignedDistrictsToAnUpazilaFilter() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L)));
        stubFilteredList(List.of());
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setChiefdomIds(List.of(10L));

        branchService.getBranchesByRegionFilters(request);

        verify(branchRepository).findBranchListWithFilters(eq(""), isNull(), eq(List.of(1L)), eq(List.of(10L)),
                any(Pageable.class));
    }

    // ---- get, create, update, delete ----

    @Test
    void get_branchOutsideScope_isForbidden() {
        Branch stored = branch(5L, 9L, 90L);
        when(branchRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(stored);
        doThrow(new ForbiddenException(1001)).when(geoScopeService).assertDistrictAndChiefdomAccessible(9L, 90L);

        assertThrows(ForbiddenException.class, () -> branchService.getBranchById(5L));
    }

    @Test
    void create_locationOutsideScope_isForbiddenAndNothingIsSaved() {
        doThrow(new ForbiddenException(1001)).when(geoScopeService).assertDistrictAndChiefdomAccessible(9L, 90L);

        assertThrows(ForbiddenException.class, () -> branchService.createBranch(request(null, 9L, 90L)));

        verify(branchRepository, never()).save(any(Branch.class));
    }

    @Test
    void create_locationInScope_isSaved() {
        Branch saved = branch(5L, 1L, 10L);
        when(branchRepository.save(any(Branch.class))).thenReturn(saved);

        branchService.createBranch(request(null, 1L, 10L));

        verify(geoScopeService).assertDistrictAndChiefdomAccessible(1L, 10L);
        verify(branchRepository).save(any(Branch.class));
    }

    @Test
    void update_branchCurrentlyOutsideScope_isForbiddenAndNothingIsSaved() {
        Branch stored = branch(5L, 9L, 90L);
        when(branchRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(stored);
        doThrow(new ForbiddenException(1001)).when(geoScopeService).assertDistrictAndChiefdomAccessible(9L, 90L);

        assertThrows(ForbiddenException.class, () -> branchService.updateBranch(request(5L, 1L, 10L)));

        verify(branchRepository, never()).save(any(Branch.class));
    }

    @Test
    void update_movingABranchOutOfScope_isForbiddenAndNothingIsSaved() {
        Branch stored = branch(5L, 1L, 10L);
        when(branchRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(stored);
        doThrow(new ForbiddenException(1001)).when(geoScopeService).assertDistrictAndChiefdomAccessible(9L, 90L);

        assertThrows(ForbiddenException.class, () -> branchService.updateBranch(request(5L, 9L, 90L)));

        verify(geoScopeService).assertDistrictAndChiefdomAccessible(1L, 10L);
        verify(branchRepository, never()).save(any(Branch.class));
    }

    @Test
    void delete_branchOutsideScope_isForbiddenAndNotDeleted() {
        Branch stored = branch(5L, 9L, 90L);
        when(branchRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(stored);
        doThrow(new ForbiddenException(1001)).when(geoScopeService).assertDistrictAndChiefdomAccessible(9L, 90L);

        assertThrows(ForbiddenException.class, () -> branchService.deleteBranch(5L));

        verify(branchRepository, never()).save(any(Branch.class));
    }
}

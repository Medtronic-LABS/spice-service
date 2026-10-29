package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchByRegionRequest;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchResponseDTO;
import com.mdtlabs.coreplatform.adminservice.service.BranchService;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchListRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchControllerTest {

    @InjectMocks
    BranchController branchController;

    @Mock
    BranchService branchService;

    @Test
    void createBranch() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        BranchDTO created = TestDataProvider.getBranchDTO();
        when(branchService.createBranch(request)).thenReturn(created);

        SuccessResponse<BranchDTO> response = branchController.createBranch(request);

        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void updateBranch() {
        BranchRequestDTO request = TestDataProvider.getBranchRequestDTO();
        request.setId(1L);
        BranchDTO updated = TestDataProvider.getBranchDTO();
        when(branchService.updateBranch(request)).thenReturn(updated);

        SuccessResponse<BranchDTO> response = branchController.updateBranch(request);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchById() {
        BranchResponseDTO branch = TestDataProvider.getBranchResponseDTO();
        when(branchService.getBranchById(1L)).thenReturn(branch);

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchById(1L);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchList() {
        ResponseListDTO<BranchResponseDTO> listResponse = new ResponseListDTO<>(List.of(TestDataProvider.getBranchResponseDTO()), 1L);
        when(branchService.getBranchList(any(BranchListRequestDTO.class))).thenReturn(listResponse);

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchList(new BranchListRequestDTO());

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchesByUser() {
        List<BranchResponseDTO> branches = List.of(TestDataProvider.getBranchResponseDTO());
        when(branchService.getBranchesByUser()).thenReturn(branches);

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchesByUser();

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchesByUser_EmptyList() {
        when(branchService.getBranchesByUser()).thenReturn(List.of());

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchesByUser();

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchesByRegionFilters() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L, 2L));
        request.setDistrictIds(List.of(10L));
        request.setChiefdomIds(List.of(100L));
        List<BranchResponseDTO> branches = List.of(TestDataProvider.getBranchResponseDTO());
        when(branchService.getBranchesByRegionFilters(request)).thenReturn(branches);

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchesByRegionFilters(request);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchesByRegionFilters_EmptyList() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of());
        request.setDistrictIds(List.of(10L));
        when(branchService.getBranchesByRegionFilters(request)).thenReturn(List.of());

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchesByRegionFilters(request);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    @SuppressWarnings("java:S1874") // exercises the deprecated alias on purpose
    void getBranchesByUnions_DeprecatedAlias() {
        BranchByRegionRequest request = new BranchByRegionRequest();
        request.setUnionIds(List.of(1L, 2L));
        List<BranchResponseDTO> branches = List.of(TestDataProvider.getBranchResponseDTO());
        when(branchService.getBranchesByRegionFilters(request)).thenReturn(branches);

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchesByUnions(request);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getBranchList_EmptyResult() {
        ResponseListDTO<BranchResponseDTO> listResponse = new ResponseListDTO<>(List.of(), 0L);
        when(branchService.getBranchList(any(BranchListRequestDTO.class))).thenReturn(listResponse);

        SuccessResponse<BranchResponseDTO> response = branchController.getBranchList(new BranchListRequestDTO());

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void deleteBranch() {
        doNothing().when(branchService).deleteBranch(1L);

        SuccessResponse<Void> response = branchController.deleteBranch(1L);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }
}

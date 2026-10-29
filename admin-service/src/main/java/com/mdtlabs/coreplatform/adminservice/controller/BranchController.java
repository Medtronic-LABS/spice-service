package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.BranchByRegionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchResponseDTO;
import com.mdtlabs.coreplatform.adminservice.service.BranchService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchListRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * REST controller for Branch CRUD, list with search/pagination, and listByUser.
 * Branch code uniqueness is validated tenant-scoped in the service.
 */
@RestController
@RequestMapping("/branch")
@RequiredArgsConstructor
public class BranchController {

    private final BranchService branchService;

    /**
     * Create a branch. Validates branch code uniqueness (tenant-scoped).
     */
    @PostMapping("/create")
    public SuccessResponse<BranchDTO> createBranch(@Valid @RequestBody BranchRequestDTO request) {
        BranchDTO created = branchService.createBranch(request);
        return new SuccessResponse<>(SuccessCode.BRANCH_SAVE, created, HttpStatus.CREATED);
    }

    /**
     * Update a branch. Validates branch code uniqueness (tenant-scoped, excluding self).
     */
    @PutMapping("/update")
    public SuccessResponse<BranchDTO> updateBranch(@Valid @RequestBody BranchRequestDTO request) {
        BranchDTO updated = branchService.updateBranch(request);
        return new SuccessResponse<>(SuccessCode.BRANCH_UPDATE, updated, HttpStatus.OK);
    }

    /**
     * Get branch by id (tenant-scoped).
     */
    @GetMapping("/{id}")
    public SuccessResponse<BranchResponseDTO> getBranchById(@PathVariable Long id) {
        BranchResponseDTO  branch = branchService.getBranchById(id);
        return new SuccessResponse<>(SuccessCode.GET_BRANCH, branch, HttpStatus.OK);
    }

    /**
     * List branches with search (name/code), pagination, and optional filters by country, districts, chiefdoms.
     * Request: {@link BranchListRequestDTO} (searchTerm, skip, limit, sort, countryId, districtIds, chiefdomIds).
     * Returns branches with nested district and chiefdom objects.
     */
    @PostMapping("/list")
    public SuccessResponse<BranchResponseDTO> getBranchList(@RequestBody BranchListRequestDTO requestDto) {
        ResponseListDTO<BranchResponseDTO> response = branchService.getBranchList(requestDto);
        return new SuccessResponse<>(SuccessCode.GET_BRANCH_LIST, response.getData(),
                response.getTotalCount(), HttpStatus.OK);
    }

    /**
     * List branches assigned to the current user (for AM/DM dropdowns and report filters).
     */
    @GetMapping("/list-by-user")
    public SuccessResponse<BranchResponseDTO> getBranchesByUser() {
        List<BranchResponseDTO> branches = branchService.getBranchesByUser();
        return new SuccessResponse<>(SuccessCode.GET_BRANCH_LIST_BY_USER, branches,
                Long.valueOf(branches.size()), HttpStatus.OK);
    }

    /**
     * List branches by district/chiefdom/union filters.
     * Request body supports one or more of: districtIds, chiefdomIds, unionIds.
     * When all three lists are provided and non-empty, unionIds take precedence.
     * The API resolves unionIds to chiefdomIds and ignores districtIds/chiefdomIds in that case.
     */
    @PostMapping("/list-by-region-filters")
    public SuccessResponse<BranchResponseDTO> getBranchesByRegionFilters(@Valid @RequestBody BranchByRegionRequest request) {
        List<BranchResponseDTO> branches = branchService.getBranchesByRegionFilters(request);
        return new SuccessResponse<>(SuccessCode.GET_BRANCH_LIST_BY_REGIONS, branches,
                Long.valueOf(branches.size()), HttpStatus.OK);
    }

    /**
     * Deprecated alias for backward compatibility.
     * Use /list-by-region-filters with BranchByRegionRequest.
     *
     * @deprecated use {@link #getBranchesByRegionFilters(BranchByRegionRequest)} instead.
     */
    @SuppressWarnings("java:S1133") // intentionally kept for backward compatibility with existing clients
    @Deprecated(since = "2026-02", forRemoval = false)
    @PostMapping("/list-by-unions")
    public SuccessResponse<BranchResponseDTO> getBranchesByUnions(@Valid @RequestBody BranchByRegionRequest request) {
        return getBranchesByRegionFilters(request);
    }

    /**
     * Soft-delete a branch by id (tenant-scoped).
     */
    @DeleteMapping("/{id}")
    public SuccessResponse<Void> deleteBranch(@PathVariable Long id) {
        branchService.deleteBranch(id);
        return new SuccessResponse<>(SuccessCode.BRANCH_DELETE, HttpStatus.OK);
    }
}

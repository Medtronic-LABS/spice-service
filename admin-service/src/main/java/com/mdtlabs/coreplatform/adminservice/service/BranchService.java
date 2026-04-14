package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.BranchByRegionRequest;
import com.mdtlabs.coreplatform.adminservice.model.dto.BranchResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchListRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;

/**
 * Service interface for Branch CRUD, list with search/pagination, and listByUser (branches assigned to current user).
 * Branch form uses District and Upazila (chiefdom) only; no Division in current scope.
 */
public interface BranchService {

    /**
     * Create a branch. Validates branch code uniqueness (tenant-scoped).
     */
    BranchDTO createBranch(BranchRequestDTO request);

    /**
     * Update a branch. Validates branch code uniqueness (tenant-scoped, excluding self).
     */
    BranchDTO updateBranch(BranchRequestDTO request);

    /**
     * Get branch by id (tenant-scoped).
     */
    BranchResponseDTO  getBranchById(Long id);

    /**
     * List branches with search (name/code), pagination, and optional filters by country, districts, chiefdoms.
     * Request: {@link BranchListRequestDTO} (searchTerm, skip, limit, sort, countryId, districtIds, chiefdomIds).
     * Returns {@link BranchResponseDTO} with nested district and chiefdom.
     */
    ResponseListDTO<BranchResponseDTO> getBranchList(BranchListRequestDTO request);

    /**
     * List branches assigned to the current user (for AM/DM dropdowns and report filters).
     */
    List<BranchResponseDTO> getBranchesByUser();

    /**
     * List branches by district/chiefdom/union filters.
     * Union IDs are resolved to chiefdom IDs before filtering.
     */
    List<BranchResponseDTO> getBranchesByRegionFilters(BranchByRegionRequest request);

    /**
     * Soft-delete a branch by id (tenant-scoped).
     */
    void deleteBranch(Long id);
}

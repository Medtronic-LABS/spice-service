package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Branch;

/**
 * Repository for Branch entity. Handles persistence and queries for branches (tenant-scoped).
 * Branch form uses District and Upazila (chiefdom) only; no Division in current scope.
 * Phase 3: list supports optional filters by countryId, districtIds, chiefdomIds.
 */
@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    String GET_BRANCH_LIST = "SELECT b FROM Branch b WHERE  b.isDeleted = false "
            + "AND (:searchTerm = '' OR LOWER(b.name) LIKE CONCAT('%', CAST(:searchTerm AS text), '%') "
            + "     OR LOWER(b.code) LIKE CONCAT('%', CAST(:searchTerm AS text), '%'))";

    String GET_BRANCH_LIST_WITH_FILTERS = GET_BRANCH_LIST
            + " AND (:countryId IS NULL OR b.districtId IN (SELECT d.id FROM District d WHERE d.countryId = :countryId)) "
            + " AND (COALESCE(:districtIds, NULL) IS NULL OR b.districtId IN :districtIds) "
            + " AND (COALESCE(:chiefdomIds, NULL) IS NULL OR b.chiefdomId IN :chiefdomIds)";

    /**
     * Find branch by id, tenant and not deleted.
     */
    Branch findByIdAndIsDeletedFalse(Long id);

    /**
     * Check if another branch exists with the same code in the same tenant (excluding given id for updates).
     */
    boolean existsByCodeIgnoreCaseAndIsDeletedFalseAndIdNot(String code, Long id);


    /**
     * Check if a branch exists with the given code in the tenant (for create).
     */
    boolean existsByCodeIgnoreCaseAndIsDeletedFalse(String code);


    /**
     * Paginated list with search by name/code, tenant-scoped.
     */
    @Query(GET_BRANCH_LIST)
    Page<Branch> findBranchList(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                Pageable pageable);

    /**
     * Paginated list with search and optional filters: countryId (via district), districtIds, chiefdomIds (Phase 3).
     * Pass null for any filter to omit it. Pass non-empty lists for districtIds/chiefdomIds.
     */
    @Query(GET_BRANCH_LIST_WITH_FILTERS)
    Page<Branch> findBranchListWithFilters(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                           @Param("countryId") Long countryId,
                                           @Param("districtIds") List<Long> districtIds,
                                           @Param("chiefdomIds") List<Long> chiefdomIds,
                                           Pageable pageable);

    /**
     * Find all branches by ids, not deleted (for listByUser).
     */
    List<Branch> findByIdInAndIsDeletedFalseOrderByNameAsc(Set<Long> branchIds);

}

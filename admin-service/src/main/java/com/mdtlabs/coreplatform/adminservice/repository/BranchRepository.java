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
 */
@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    String GET_BRANCH_LIST = "SELECT b FROM Branch b WHERE b.tenantId = :tenantId "
            + "AND b.isDeleted = false "
            + "AND (:searchTerm IS NULL OR LOWER(b.name) LIKE CONCAT('%', LOWER(:searchTerm), '%') "
            + "     OR LOWER(b.code) LIKE CONCAT('%', LOWER(:searchTerm), '%'))";

    /**
     * Find branch by id, tenant and not deleted.
     */
    Branch findByIdAndTenantIdAndIsDeletedFalse(Long id, Long tenantId);

    /**
     * Check if another branch exists with the same code in the same tenant (excluding given id for updates).
     */
    boolean existsByCodeIgnoreCaseAndTenantIdAndIsDeletedFalseAndIdNot(String code, Long tenantId, Long id);

    /**
     * Check if a branch exists with the given code in the tenant (for create).
     */
    boolean existsByCodeIgnoreCaseAndTenantIdAndIsDeletedFalse(String code, Long tenantId);

    /**
     * Paginated list with search by name/code, tenant-scoped.
     */
    @Query(GET_BRANCH_LIST)
    Page<Branch> findBranchList(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                @Param(Constants.TENANT_IDS_CLAIM) Long tenantId,
                                Pageable pageable);

    /**
     * Find all branches by ids and tenant, not deleted (for listByUser).
     */
    List<Branch> findByIdInAndTenantIdAndIsDeletedFalseOrderByNameAsc(Set<Long> branchIds, Long tenantId);
}

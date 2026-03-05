package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.UserBranch;

/**
 * Repository for UserBranch (user–branch assignment for AM/DM dropdowns and report filters).
 */
@Repository
public interface UserBranchRepository extends JpaRepository<UserBranch, Long> {

    /**
     * Find all branch IDs assigned to the given user in the tenant.
     */
    @Query("SELECT ub.branchId FROM UserBranch ub WHERE ub.userId = :userId AND ub.tenantId = :tenantId AND ub.isDeleted = false")
    List<Long> findBranchIdsByUserIdAndTenantId(@Param(Constants.USER_ID_PARAM) Long userId,
                                                @Param(Constants.TENANT_IDS_CLAIM) Long tenantId);
}

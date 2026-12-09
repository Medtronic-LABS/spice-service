package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.UserDivision;

/**
 * Repository for user–division assignment used by division-scoped geo scoping (UHIS-3593).
 */
@Repository
public interface UserDivisionRepository extends JpaRepository<UserDivision, Long> {

    @Query("SELECT ud.divisionId FROM UserDivision ud WHERE ud.userId = :userId "
            + "AND ud.isDeleted = false AND ud.isActive = true")
    List<Long> findDivisionIdsByUserId(@Param(Constants.USER_ID_PARAM) Long userId);
}

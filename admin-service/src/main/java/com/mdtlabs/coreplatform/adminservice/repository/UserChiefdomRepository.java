package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.UserChiefdom;

/**
 * Repository for user–chiefdom (upazila) assignment used by Area Manager geo scoping.
 */
@Repository(value = "adminUserChiefdomRepository")
public interface UserChiefdomRepository extends JpaRepository<UserChiefdom, Long> {

    @Query("SELECT uc.chiefdomId FROM UserChiefdom uc WHERE uc.userId = :userId "
            + "AND uc.isDeleted = false AND uc.isActive = true")
    List<Long> findChiefdomIdsByUserId(@Param(Constants.USER_ID_PARAM) Long userId);
}

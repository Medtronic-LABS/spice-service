package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.UserDistrict;

/**
 * Repository for user–district assignment used by Divisional Manager geo scoping.
 */
@Repository
public interface UserDistrictRepository extends JpaRepository<UserDistrict, Long> {

    @Query("SELECT ud.districtId FROM UserDistrict ud WHERE ud.userId = :userId "
            + "AND ud.isDeleted = false AND ud.isActive = true")
    List<Long> findDistrictIdsByUserId(@Param(Constants.USER_ID_PARAM) Long userId);
}

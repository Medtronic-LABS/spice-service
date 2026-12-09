package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

/**
 * Repository for read-only user checks in admin-service (e.g. super user validation).
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Returns true when the user has the given role name and is active and not deleted.
     */
    boolean existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(Long id, String roleName);

    /**
     * UHIS-3593 P1 fix: the token's {@code geoScopeLevel} can be missing or stale (a session that
     * started before this role's level existed, or a role granted after login), so this re-reads
     * the user's CURRENT active roles' {@code geo_scope_level} straight from the database -
     * independent of what the token already says - for {@link com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeServiceImpl}
     * to fold into the resolved roles.
     */
    @Query("select distinct r.geoScopeLevel from User u join u.roles r "
            + "where u.id = :id and r.isDeleted = false and r.isActive = true and r.geoScopeLevel is not null")
    List<String> findActiveGeoScopeLevelsByUserId(@Param("id") Long id);
}

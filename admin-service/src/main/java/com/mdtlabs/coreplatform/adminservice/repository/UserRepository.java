package com.mdtlabs.coreplatform.adminservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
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
}

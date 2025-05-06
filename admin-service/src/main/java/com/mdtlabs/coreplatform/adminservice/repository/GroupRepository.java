package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.entity.Group;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the Medication Group related action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Jayarathinam P
 */
@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    /**
     * <p>
     * This method is used to find the group by id and isActive and isDeleted
     * </p>
     *
     * @return the group
     */
    List<Group> findAllByIsActiveTrueAndIsDeletedFalse();

    /**
     * <p>
     * This method is used to find the group by id and isActive and isDeleted
     * </p>
     *
     * @param ids the ids of the group
     * @return the group
     */
    Set<Group> findByIdInAndIsActiveTrueAndIsDeletedFalse(Set<Long> ids);

    /**
     * <p>
     * This method is used to find the group by name and isActive and isDeleted
     * </p>
     *
     * @param name the name of the group
     * @return the group
     */
    Group findByNameAndIsActiveTrueAndIsDeletedFalse(String name);
}


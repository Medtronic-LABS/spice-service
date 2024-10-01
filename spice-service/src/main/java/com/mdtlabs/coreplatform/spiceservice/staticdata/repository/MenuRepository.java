package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 */
public interface MenuRepository extends JpaRepository<Menu, Long> {

    /**
     * Finds menu by roleName.
     *
     * @param name
     * @return
     */
    Menu findByRoleNameAndIsActiveTrueAndIsDeletedFalse(String name);

    /**
     * Finds menu by roleName.
     *
     * @param roleNames
     * @return
     */
    List<Menu> findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(List<String> roleNames);

}

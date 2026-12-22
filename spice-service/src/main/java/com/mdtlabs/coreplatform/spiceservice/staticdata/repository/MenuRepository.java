package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 */
@Repository
public interface MenuRepository extends JpaRepository<Menu, Long> {

    String GET_MENU = "SELECT * FROM Menu WHERE role_name =:name AND (country_id =:countryId OR country_id IS NULL) AND :appType = ANY(app_types)";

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

    /**
     * Finds menu by roleName and countryId.
     *
     * @param name      the name of the role
     * @param countryId the ID of the country
     * @param appType
     * @return a list of Menu objects that match the roleName and countryId criteria
     */
    @Query(value = GET_MENU, nativeQuery = true)
    List<Menu> getMenuByRole(@Param("name") String name, @Param("countryId") Long countryId, @Param("appType") String appType);

    /** The row the menu admin API upserts: same key as uq_menu_role_country_app_types (UHIS-3208), NULL country = 0. */
    String GET_MENU_FOR_UPSERT = "SELECT * FROM Menu WHERE role_name = :name AND COALESCE(country_id, 0) = COALESCE(:countryId, 0) "
            + "AND app_types = ARRAY[CAST(:appType AS varchar)] AND is_deleted = false";

    @Query(value = GET_MENU_FOR_UPSERT, nativeQuery = true)
    Menu findForUpsert(@Param("name") String name, @Param("countryId") Long countryId, @Param("appType") String appType);

    boolean existsByRoleNameAndIsDeletedFalse(String roleName);
    
}

package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;


/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @since Dec 26, 2023
 * @author Karthick M
 */
@Repository
public interface VillageRepository extends JpaRepository<Village, Long> {

    String GET_VILLAGES = "FROM Village as village WHERE (:countryId is null OR village.countryId=:countryId)"
    + " AND (:districtId is null OR village.districtId=:districtId) AND (:chiefdomId is null OR village.chiefdomId=:chiefdomId)"
    + " AND village.isDeleted=false AND village.isActive=true"
    + " AND (COALESCE(:searchTerm) IS NULL OR (LOWER(village.name) LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%'))) " ;

    String GET_VILLAGES_BY_COUNTRY = "FROM Village as village WHERE (:countryId is null OR village.countryId=:countryId)"
    + " AND village.isDeleted=false AND village.isActive=true";

    String SELECTION_PARAMS = "SELECT country.id AS countryId, country.name AS countryName, " 
    + "chiefdom.id AS chiefdomId, chiefdom.name AS chiefdomName, "
    + "district.id AS districtId, district.name AS districtName, "
    + "village.id AS villageId, village.name AS villageName, village.TYPE AS villageType, "
    + "country.region_code as countryCode, district.code AS districtCode, chiefdom.code AS chiefdomCode , village.code AS villageCode, "
    + "country.tenant_id AS countryTenantId, district.tenant_id AS districtTenantId, chiefdom.tenant_id AS chiefdomTenantId";

    String SELECTION_PARAMS_FOR_VILLAGE = "SELECT country.id AS countryId, country.name AS countryName, " 
    + "chiefdom.id AS chiefdomId, chiefdom.name AS chiefdomName, "
    + "district.id AS districtId, district.name AS districtName, "
    + "village.id AS id, village.name AS name, village.TYPE AS villageType, "
    + "country.region_code as countryCode, district.code AS districtCode, chiefdom.code AS chiefdomCode , village.code AS villageCode ";

    String GET_REGION_DETAILS_QUERY_LEFT_JOIN = " FROM country AS country "
    + " LEFT JOIN district AS district ON country.id = district.country_id "
    + "LEFT JOIN chiefdom AS chiefdom ON district.id = chiefdom.district_id "
    + "LEFT JOIN village AS village ON chiefdom.id = village.chiefdom_id ";

    String GET_REGION_DETAILS_QUERY_JOIN = " FROM country AS country "
    + " JOIN district AS district ON country.id = district.country_id "
    + " JOIN chiefdom AS chiefdom ON district.id = chiefdom.district_id "
    + " JOIN village AS village ON chiefdom.id = village.chiefdom_id ";

    String GET_REGION_DETAILS = SELECTION_PARAMS + GET_REGION_DETAILS_QUERY_LEFT_JOIN; 

    String GET_REGION_DETAILS_BY_COUNTRY = SELECTION_PARAMS +  GET_REGION_DETAILS_QUERY_LEFT_JOIN + "WHERE country.id=:countryId";

    String GET_VILLAGES_BY_IDS = SELECTION_PARAMS_FOR_VILLAGE + GET_REGION_DETAILS_QUERY_JOIN + "WHERE village.id in (:ids)";

    String GET_REGION_DETAILS_BY_SEARCH = SELECTION_PARAMS +  GET_REGION_DETAILS_QUERY_JOIN + "WHERE country.id=:countryId" 
    + " AND (:searchTerm is null OR (lower(country.name) LIKE CONCAT('%',lower(:searchTerm),'%') OR "
    + " lower(chiefdom.name) LIKE CONCAT('%',lower(:searchTerm),'%') OR " 
    + "lower(district.name) LIKE CONCAT('%',lower(:searchTerm),'%') OR "
    + "lower(village.name) LIKE CONCAT('%',lower(:searchTerm),'%')))";

    /**
     * Finds village by list of ids and isDeleted and isActive.
     * 
     * @param linkedVillageIds
     * @param isDeleted
     * @param isActive
     * @return List<Village>
     */
    List<Village> findByIdInAndIsDeletedAndIsActive(List<Long> linkedVillageIds, boolean isDeleted, boolean isActive);

    /**
     * Gets Villages based on countryId and districtId and chiefomId
     * 
     * @param countryId
     * @param districtId
     * @param chiefdomId
     * @return List<Village>
     */
    @Query(value = GET_VILLAGES)
    List<Village> getVillages(@Param("countryId") Long countryId, @Param("districtId") Long districtId, @Param("chiefdomId") Long chiefdomId, @Param("searchTerm") String searchTerm);
    /**
     * Finds village isDeleted and isActive.
     * 
     * @param isDeleted
     * @param isActive
     * @return List<Village>
     */
    List<Village> findByIsDeletedFalseAndIsActiveTrue();

    /**
     * Finds village by id and isDeleted and isActive.
     * 
     * @param id
     * @return Village
     */
    Village findByIdAndIsDeletedFalseAndIsActiveTrue(Long id);

    /**
     * Finds village by countryId.
     * 
     * @param countryId
     * @param pageable
     * @return List<Map<String, Object>>
     */
    @Query(value = GET_REGION_DETAILS_BY_SEARCH, nativeQuery = true)
    Page<Map<String, Object>> getRegionDetailsByCountry(@Param("countryId") Long countryId, @Param("searchTerm") String searchTerm, Pageable pageable);

    /**
     * Finds village by countryId.
     * 
     * @param countryId
     * @param pageable
     * @return List<Map<String, Object>>
     */
    @Query(value = GET_REGION_DETAILS, nativeQuery = true)
    List<Map<String, Object>> getRegionDetails();

    /**
     * Finds village by countryId.
     * 
     * @param countryId
     * @param pageable
     * @return List<Map<String, Object>>
     */
    @Query(value = GET_REGION_DETAILS_BY_COUNTRY, nativeQuery = true)
    List<Map<String, Object>> getRegionDetails(@Param("countryId") Long countryId);

    /**
     * Finds village by ids.
     * 
     * @param countryId
     * @return List<Map<String, Object>>
     */
    @Query(value = GET_VILLAGES_BY_IDS, nativeQuery = true)
    List<Map<String, Object>> getVillagesByIds(@Param("ids") List<Long> countryId);
    

}

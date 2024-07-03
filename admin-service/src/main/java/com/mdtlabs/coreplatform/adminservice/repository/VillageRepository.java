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
 * database. This class used to perform all the Village module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Karthick M
 * @since Dec 26, 2023
 */
@Repository
public interface VillageRepository extends JpaRepository<Village, Long> {

    String GET_VILLAGES = "FROM Village as village WHERE (:countryId is null OR village.countryId=:countryId)"
            + " AND (:districtId is null OR village.districtId=:districtId) AND (:chiefdomId is null OR village.chiefdomId=:chiefdomId)"
            + " AND village.isDeleted=false AND village.isActive=true"
            + " AND (COALESCE(:searchTerm) IS NULL OR (LOWER(village.name) LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%'))) ";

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

    String GET_REGION_DETAILS_BY_COUNTRY = SELECTION_PARAMS + GET_REGION_DETAILS_QUERY_LEFT_JOIN + "WHERE country.id=:countryId";

    String GET_VILLAGES_BY_IDS = SELECTION_PARAMS_FOR_VILLAGE + GET_REGION_DETAILS_QUERY_JOIN + "WHERE village.id in (:ids)";

    String GET_REGION_DETAILS_BY_SEARCH = SELECTION_PARAMS + GET_REGION_DETAILS_QUERY_JOIN + "WHERE country.id=:countryId"
            + " AND (:searchTerm is null OR (lower(country.name) LIKE CONCAT('%',lower(:searchTerm),'%') OR "
            + " lower(chiefdom.name) LIKE CONCAT('%',lower(:searchTerm),'%') OR "
            + "lower(district.name) LIKE CONCAT('%',lower(:searchTerm),'%') OR "
            + "lower(village.name) LIKE CONCAT('%',lower(:searchTerm),'%')))";

    /**
     * Finds villages by a list of IDs, deletion status, and activity status.
     * <p>
     * This method retrieves a list of {@link Village} entities based on their IDs, ensuring they match the specified
     * deletion and activity status. It is useful for filtering villages that are active and not deleted, based on a
     * predefined list of village IDs.
     * </p>
     *
     * @param linkedVillageIds A list of village IDs to filter the villages.
     * @param isDeleted        The deletion status to filter the villages. If true, only deleted villages are retrieved.
     * @param isActive         The activity status to filter the villages. If true, only active villages are retrieved.
     * @return A list of {@link Village} entities that match the criteria.
     */
    List<Village> findByIdInAndIsDeletedAndIsActive(List<Long> linkedVillageIds, boolean isDeleted, boolean isActive);

    /**
     * Retrieves a list of villages based on country ID, district ID, and chiefdom ID, including an optional search term.
     * <p>
     * This method fetches a list of {@link Village} entities that belong to a specified country, district, and chiefdom.
     * It supports an optional search term to further filter the villages by name. This is particularly useful for
     * applications needing to display villages based on geographical administrative divisions while also providing
     * a search functionality to narrow down the results.
     * </p>
     *
     * @param countryId  The ID of the country to which the villages must belong.
     * @param districtId The ID of the district to which the villages must belong.
     * @param chiefdomId The ID of the chiefdom to which the villages must belong.
     * @param searchTerm An optional search term for filtering the villages by name. Supports partial matches.
     * @return A list of {@link Village} entities matching the specified criteria.
     */
    @Query(value = GET_VILLAGES)
    List<Village> getVillages(@Param("countryId") Long countryId, @Param("districtId") Long districtId, @Param("chiefdomId") Long chiefdomId, @Param("searchTerm") String searchTerm);

    /**
     * Retrieves all villages that are active and not marked as deleted.
     * <p>
     * This method is used to fetch a list of Village entities that are currently active and have not been marked as deleted.
     * It is particularly useful for operations that require a list of all active villages without any additional filtering criteria.
     * </p>
     *
     * @return A list of {@link Village} entities that are active and not deleted.
     */
    List<Village> findByIsDeletedFalseAndIsActiveTrue();

    /**
     * Retrieves a specific village by its ID, ensuring it is active and not marked as deleted.
     * <p>
     * This method fetches a single Village entity based on its unique identifier, provided that the village is active and has not been marked as deleted.
     * It is particularly useful for operations that require fetching a specific village's details while ensuring the village is currently active.
     * </p>
     *
     * @param id The unique identifier of the Village entity to retrieve.
     * @return The Village entity if found and active, null otherwise.
     */
    Village findByIdAndIsDeletedFalseAndIsActiveTrue(Long id);

    /**
     * Retrieves detailed information about regions based on a country ID and an optional search term.
     * <p>
     * This method performs a native query to fetch detailed information about regions (countries, districts, chiefdoms, and villages)
     * based on the provided country ID and an optional search term. The search term is applied to the names of countries, districts,
     * chiefdoms, and villages to filter the results. This method supports pagination and is particularly useful for applications
     * that require detailed geographical information with flexible search capabilities.
     * </p>
     *
     * @param countryId  The ID of the country for which to retrieve region details.
     * @param searchTerm An optional search term to filter the results by matching it with the names of countries, districts, chiefdoms, and villages.
     * @param pageable   A {@link Pageable} object to determine the pagination parameters.
     * @return A {@link Page} of {@link Map} objects, each representing detailed information about a region.
     */
    @Query(value = GET_REGION_DETAILS_BY_SEARCH, nativeQuery = true)
    Page<Map<String, Object>> getRegionDetailsByCountry(@Param("countryId") Long countryId, @Param("searchTerm") String searchTerm, Pageable pageable);

    /**
     * Retrieves detailed information about all regions.
     * <p>
     * This method performs a native query to fetch detailed information about all regions (countries, districts, chiefdoms, and villages).
     * It does not apply any filtering criteria and is useful for applications that require a comprehensive list of geographical information
     * without any restrictions. The method returns a list of {@link Map} objects, each representing detailed information about a region.
     * </p>
     *
     * @return A {@link List} of {@link Map} objects, each representing detailed information about a region.
     */
    @Query(value = GET_REGION_DETAILS, nativeQuery = true)
    List<Map<String, Object>> getRegionDetails();

    /**
     * Retrieves detailed information about regions based on a specific country ID.
     * <p>
     * This method performs a native query to fetch detailed information about regions (countries, districts, chiefdoms, and villages)
     * based on the provided country ID. It is particularly useful for applications that require detailed geographical information
     * within a specific country without applying any additional filtering criteria. The method returns a list of {@link Map} objects,
     * each representing detailed information about a region within the specified country.
     * </p>
     *
     * @param countryId The ID of the country for which to retrieve region details.
     * @return A {@link List} of {@link Map} objects, each representing detailed information about a region within the specified country.
     */
    @Query(value = GET_REGION_DETAILS_BY_COUNTRY, nativeQuery = true)
    List<Map<String, Object>> getRegionDetails(@Param("countryId") Long countryId);

    /**
     * Retrieves detailed information about villages based on a list of village IDs.
     * <p>
     * This method performs a native query to fetch detailed information about villages specified by a list of village IDs.
     * The information includes the village's name, type, and code, as well as details of the corresponding country, district, and chiefdom.
     * It is useful for applications that need to retrieve detailed information about specific villages.
     * </p>
     *
     * @param countryId A list of village IDs for which to retrieve detailed information.
     * @return A list of {@link Map} objects, each representing detailed information about a village.
     */
    @Query(value = GET_VILLAGES_BY_IDS, nativeQuery = true)
    List<Map<String, Object>> getVillagesByIds(@Param("ids") List<Long> countryId);

}

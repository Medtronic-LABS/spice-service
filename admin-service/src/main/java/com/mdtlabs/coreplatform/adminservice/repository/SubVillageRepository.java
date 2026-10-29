package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the SubVillage module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 05, 2026
 */
@Repository
public interface SubVillageRepository extends JpaRepository<SubVillage, Long> {

    String GET_SUB_VILLAGES = "FROM SubVillage as subVillage WHERE (:countryId is null OR subVillage.countryId=:countryId)"
            + " AND (:districtId is null OR subVillage.districtId=:districtId) AND (:chiefdomId is null OR subVillage.chiefdomId=:chiefdomId)"
            + " AND (:villageId is null OR subVillage.villageId=:villageId)"
            + " AND subVillage.isDeleted=false AND subVillage.isActive=true"
            + " AND (COALESCE(:searchTerm) IS NULL OR (LOWER(subVillage.name) LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%')))";

    String GET_SUB_VILLAGES_BY_VILLAGE_IDS_FILTER = "FROM SubVillage as subVillage WHERE (:countryId is null OR subVillage.countryId=:countryId)"
            + " AND (:districtId is null OR subVillage.districtId=:districtId) AND (:chiefdomId is null OR subVillage.chiefdomId=:chiefdomId)"
            + " AND subVillage.villageId IN (:villageIds)"
            + " AND subVillage.isDeleted=false AND subVillage.isActive=true"
            + " AND (COALESCE(:searchTerm) IS NULL OR (LOWER(subVillage.name) LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%')))";

    String GET_SUB_VILLAGES_BY_VILLAGE_ID = "FROM SubVillage as subVillage WHERE subVillage.villageId=:villageId"
            + " AND subVillage.isDeleted=false AND subVillage.isActive=true"
            + " AND (COALESCE(:searchTerm) IS NULL OR (LOWER(subVillage.name) LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%')))";

    String GET_SUB_VILLAGES_BY_VILLAGE_IDS = "FROM SubVillage as subVillage WHERE subVillage.villageId IN (:villageIds)"
            + " AND subVillage.isDeleted=false AND subVillage.isActive=true";

    String GET_SUB_VILLAGES_BY_IDS = "SELECT subVillage.id AS id, subVillage.name AS name, subVillage.code AS code, "
            + "subVillage.type AS type, subVillage.villageId AS villageId, subVillage.countryId AS countryId, "
            + "subVillage.districtId AS districtId, subVillage.chiefdomId AS chiefdomId, "
            + "chiefdom.code AS chiefdomCode, district.code AS districtCode "
            + "FROM SubVillage as subVillage "
            + "LEFT JOIN Chiefdom as chiefdom ON subVillage.chiefdomId = chiefdom.id "
            + "LEFT JOIN District as district ON subVillage.districtId = district.id "
            + "WHERE subVillage.id IN (:ids) AND subVillage.isDeleted=false AND subVillage.isActive=true";

    String GET_UNLINKED_SUB_VILLAGES = "SELECT * FROM sub_village AS sv LEFT JOIN health_facility_village hfv ON sv.village_id = "
            + "hfv.village_id WHERE (:countryId IS NULL OR sv.country_id=:countryId) AND "
            + "(:districtId IS NULL OR sv.district_id=:districtId) AND (:chiefdomId IS NULL OR sv.chiefdom_id=:chiefdomId) "
            + "AND (:villageId IS NULL OR sv.village_id=:villageId)"
            + " AND (hfv.health_facility_id IS NULL OR hfv.health_facility_id = :healthFacilityId)"
            + " AND sv.is_deleted=false AND sv.is_active=true AND (COALESCE(:searchTerm) IS NULL OR (LOWER(sv.name) "
            + "LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%')))";

    /**
     * Retrieves a list of sub villages based on country ID, district ID, chiefdom ID, and village ID, including an optional search term.
     * <p>
     * This method fetches a list of {@link SubVillage} entities that belong to a specified country, district, chiefdom, and village.
     * It supports an optional search term to further filter the sub villages by name. This is particularly useful for
     * applications needing to display sub villages based on geographical administrative divisions while also providing
     * a search functionality to narrow down the results.
     * </p>
     *
     * @param countryId  The ID of the country to which the sub villages must belong.
     * @param districtId The ID of the district to which the sub villages must belong.
     * @param chiefdomId The ID of the chiefdom to which the sub villages must belong.
     * @param villageId  The ID of the village to which the sub villages must belong.
     * @param searchTerm An optional search term for filtering the sub villages by name. Supports partial matches.
     * @return A list of {@link SubVillage} entities matching the specified criteria.
     */
    @Query(value = GET_SUB_VILLAGES)
    List<SubVillage> getSubVillages(@Param(Constants.COUNTRY_ID) Long countryId, 
                                     @Param(Constants.DISTRICT_ID) Long districtId, 
                                     @Param(Constants.CHIEFDOM_ID) Long chiefdomId,
                                     @Param(Constants.VILLAGE_ID) Long villageId, 
                                     @Param(Constants.SEARCH_TERM_FIELD) String searchTerm);

    /**
     * Retrieves a list of sub villages filtered by multiple village IDs and other optional criteria.
     * <p>
     * This method fetches sub villages that belong to any of the specified village IDs.
     * Other filters (country, district, chiefdom, search term) remain optional.
     * </p>
     *
     * @param countryId  The ID of the country (optional).
     * @param districtId The ID of the district (optional).
     * @param chiefdomId The ID of the chiefdom (optional).
     * @param villageIds The list of village IDs to filter by (required, must not be empty).
     * @param searchTerm An optional search term for filtering by name.
     * @return A list of {@link SubVillage} entities matching the specified criteria.
     */
    @Query(value = GET_SUB_VILLAGES_BY_VILLAGE_IDS_FILTER)
    List<SubVillage> getSubVillagesByVillageIdsFilter(@Param(Constants.COUNTRY_ID) Long countryId,
                                                      @Param(Constants.DISTRICT_ID) Long districtId,
                                                      @Param(Constants.CHIEFDOM_ID) Long chiefdomId,
                                                      @Param("villageIds") List<Long> villageIds,
                                                      @Param(Constants.SEARCH_TERM_FIELD) String searchTerm);

    /**
     * Retrieves a list of sub villages by parent village ID, including an optional search term.
     * <p>
     * This method fetches a list of {@link SubVillage} entities that belong to a specified parent village.
     * It supports an optional search term to further filter the sub villages by name.
     * </p>
     *
     * @param villageId  The ID of the parent village to which the sub villages must belong.
     * @param searchTerm An optional search term for filtering the sub villages by name. Supports partial matches.
     * @return A list of {@link SubVillage} entities matching the specified criteria.
     */
    @Query(value = GET_SUB_VILLAGES_BY_VILLAGE_ID)
    List<SubVillage> getSubVillagesByVillageId(@Param(Constants.VILLAGE_ID) Long villageId, 
                                                @Param(Constants.SEARCH_TERM_FIELD) String searchTerm);

    /**
     * Retrieves detailed information about sub villages based on a list of sub village IDs.
     * <p>
     * This method performs a query to fetch detailed information about sub villages specified by a list of sub village IDs.
     * The information includes the sub village's name, code, type, and details of the corresponding village, country, district, and chiefdom.
     * It is useful for applications that need to retrieve detailed information about specific sub villages.
     * </p>
     *
     * @param ids A list of sub village IDs for which to retrieve detailed information.
     * @return A list of {@link Object} arrays, each representing detailed information about a sub village.
     */
    @Query(value = GET_SUB_VILLAGES_BY_IDS)
    List<Object[]> getSubVillagesByIds(@Param("ids") List<Long> ids);

    /**
     * <p>
     * Gets Sub Villages that are not linked to any Health facilities based on countryId, districtId, chiefdomId, and villageId
     * </p>
     *
     * @param countryId      {@link Long} - country Id
     * @param districtId     {@link Long} - District ID
     * @param chiefdomId     {@link Long} - Chiefdom ID
     * @param villageId      {@link Long} - Village ID
     * @param healthFacilityId {@link Long} - Health Facility ID
     * @param searchTerm     {@link String} - search term
     * @return {@link List<SubVillage>}  - List of sub village entity
     */
    @Query(value = GET_UNLINKED_SUB_VILLAGES, nativeQuery = true)
    List<SubVillage> getUnlinkedSubVillages(@Param(Constants.COUNTRY_ID) Long countryId, 
                                            @Param(Constants.DISTRICT_ID) Long districtId,
                                            @Param(Constants.CHIEFDOM_ID) Long chiefdomId,
                                            @Param(Constants.VILLAGE_ID) Long villageId,
                                            @Param(Constants.HEALTHFACILITY_ID) Long healthFacilityId,
                                            @Param(Constants.SEARCH_TERM_FIELD) String searchTerm);

    /**
     * Retrieves a specific sub village by its ID, ensuring it is active and not marked as deleted.
     * <p>
     * This method fetches a single SubVillage entity based on its unique identifier, provided that the sub village is active and has not been marked as deleted.
     * It is particularly useful for operations that require fetching a specific sub village's details while ensuring the sub village is currently active.
     * </p>
     *
     * @param id The unique identifier of the SubVillage entity to retrieve.
     * @return The SubVillage entity if found and active, null otherwise.
     */
    SubVillage findByIdAndIsDeletedFalseAndIsActiveTrue(Long id);

    /**
     * Finds sub villages by a list of IDs, deletion status, and activity status.
     * <p>
     * This method retrieves a list of {@link SubVillage} entities based on their IDs, ensuring they match the specified
     * deletion and activity status. It is useful for filtering sub villages that are active and not deleted, based on a
     * predefined list of sub village IDs.
     * </p>
     *
     * @param linkedSubVillageIds A list of sub village IDs to filter the sub villages.
     * @param isDeleted          The deletion status to filter the sub villages. If true, only deleted sub villages are retrieved.
     * @param isActive           The activity status to filter the sub villages. If true, only active sub villages are retrieved.
     * @return A list of {@link SubVillage} entities that match the criteria.
     */
    List<SubVillage> findByIdInAndIsDeletedAndIsActive(List<Long> linkedSubVillageIds, boolean isDeleted, boolean isActive);

    /**
     * Retrieves all sub village codes for a specific village ID.
     * <p>
     * This method is used to get all existing codes for sub villages within a specific village.
     * It is particularly useful for code generation to ensure uniqueness.
     * </p>
     *
     * @param villageId The ID of the parent village.
     * @return A list of sub village codes (strings) for the specified village.
     */
    @Query("SELECT sv.code FROM SubVillage sv WHERE sv.villageId = :villageId AND sv.isDeleted = false AND sv.code IS NOT NULL")
    List<String> findCodesByVillageId(@Param(Constants.VILLAGE_ID) Long villageId);

    /**
     * Checks if a sub village code already exists for a specific village.
     * <p>
     * This method is used to validate code uniqueness within a village before creating or updating a sub village.
     * </p>
     *
     * <p>
     * The {@code TRIM(sv.code) <> ''} predicate is redundant for a non-blank {@code code} but repeats the predicate of
     * the partial unique index {@code sub_village_code_village_active_uidx}, which PostgreSQL needs in order to prove
     * the index applies; without it every call is a sequential scan. Callers must therefore pass a non-blank code.
     * </p>
     *
     * @param code     The non-blank code to check for uniqueness.
     * @param villageId The ID of the parent village.
     * @return true if the code exists, false otherwise.
     */
    @Query("SELECT COUNT(sv) > 0 FROM SubVillage sv WHERE sv.code = :code AND sv.villageId = :villageId AND sv.isDeleted = false AND TRIM(sv.code) <> ''")
    boolean existsByCodeAndVillageId(@Param("code") String code, @Param(Constants.VILLAGE_ID) Long villageId);

    /**
     * Finds the non-deleted sub village with the given non-blank code under a village. Carries the
     * {@code TRIM(sv.code) <> ''} predicate of the partial unique index so that index is used (see
     * {@link #existsByCodeAndVillageId}).
     *
     * @param code      The non-blank sub village code.
     * @param villageId The ID of the parent village.
     * @return the matching sub village, or null.
     */
    @Query("SELECT sv FROM SubVillage sv WHERE sv.code = :code AND sv.villageId = :villageId AND sv.isDeleted = false AND TRIM(sv.code) <> ''")
    SubVillage findByCodeAndVillageIdAndIsDeletedFalse(@Param("code") String code, @Param(Constants.VILLAGE_ID) Long villageId);

    SubVillage findByNameIgnoreCaseAndVillageIdAndIsDeletedFalse(String name, Long villageId);

    /**
     * Retrieves a list of sub villages by multiple village IDs.
     * <p>
     * This method fetches all sub villages that belong to any of the specified village IDs.
     * It is useful for batch retrieval of sub villages for multiple villages.
     * </p>
     *
     * @param villageIds A list of village IDs for which to retrieve sub villages.
     * @return A list of {@link SubVillage} entities that belong to any of the specified villages.
     */
    @Query(value = GET_SUB_VILLAGES_BY_VILLAGE_IDS)
    List<SubVillage> getSubVillagesByVillageIds(@Param("villageIds") List<Long> villageIds);

    /**
     * Active sub-village (village) options under one parent, ordered by name. Not scoped to the caller's assigned region.
     *
     * @param parentId parent location ID
     * @return id/name/parentId options
     */
    @Query("SELECT new com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO(s.id, s.name, s.villageId) "
            + "FROM SubVillage s WHERE s.villageId = :parentId AND s.isDeleted = false "
            + "AND s.isActive = true ORDER BY s.name")
    List<RegionOptionDTO> findRegionOptionsByParentId(@Param("parentId") Long parentId);

    /**
     * Whether an active, non-deleted sub-village (village) exists with the given ID.
     *
     * @param id sub-village (village) ID
     * @return true if present
     */
    boolean existsByIdAndIsDeletedFalseAndIsActiveTrue(Long id);
}

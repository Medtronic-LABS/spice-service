package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SsSubVillage;

/**
 * <p>
 * This is the repository class for communicating between server side and
 * database. This class is used to perform all the SS-Sub-Village assignment module actions in database.
 * The unique constraint (one sub-village to one SS) is enforced at database level via partial unique index.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@Repository
public interface SsSubVillageRepository extends JpaRepository<SsSubVillage, Long> {

    /**
     * Find active assignments for given sub-village IDs.
     * <p>
     * Used to check if sub-villages are already assigned to any SS.
     * This method is critical for validation before assignment to ensure
     * the one-to-one constraint (one sub-village to one SS) is maintained.
     * </p>
     *
     * @param subVillageIds List of sub-village IDs to check.
     * @return List of active SS-sub-village assignments for the given sub-village IDs.
     */
    List<SsSubVillage> findBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse(List<Long> subVillageIds);

    /**
     * Find currently open assignments for the given sub-village IDs.
     * Closed historical rows do not reserve a sub-village.
     *
     * @param subVillageIds List of sub-village IDs to check.
     * @return List of currently open assignments.
     */
    List<SsSubVillage> findBySubVillageIdInAndEffectiveToIsNull(List<Long> subVillageIds);

    /**
     * Check if a specific sub-village is already assigned to an SS.
     * <p>
     * Used for validation before assignment. Due to the unique constraint at database level,
     * this method will return at most one result. If a result is found, the sub-village
     * is already assigned to another SS and cannot be assigned again.
     * </p>
     *
     * @param subVillageId The sub-village ID to check.
     * @return An Optional containing the SsSubVillage assignment if found, empty if available.
     */
    Optional<SsSubVillage> findBySubVillageIdAndIsActiveTrueAndIsDeletedFalse(Long subVillageId);

    /**
     * Check whether a sub-village has a currently open assignment.
     *
     * @param subVillageId The sub-village ID to check.
     * @return An Optional containing the open assignment if found.
     */
    Optional<SsSubVillage> findBySubVillageIdAndEffectiveToIsNull(Long subVillageId);

    /**
     * Get all sub-villages assigned to a specific SS.
     * <p>
     * This method retrieves all active sub-village assignments for a given SS.
     * Used to display which sub-villages are assigned to an SS.
     * </p>
     *
     * @param shasthyaShebikaId The ID of the Shasthya Shebika.
     * @return List of active SS-sub-village assignments for the given SS.
     */
    List<SsSubVillage> findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(Long shasthyaShebikaId);

    /**
     * Get all non-deleted assignments for a specific SS (active and inactive).
     * <p>
     * Full entities are intentionally returned (instead of a projection) because
     * assignment rows are mutated in-place and persisted via {@code saveAll}.
     * </p>
     *
     * @param shasthyaShebikaId The ID of the Shasthya Shebika.
     * @return List of non-deleted assignments.
     */
    List<SsSubVillage> findByShasthyaShebikaIdAndIsDeletedFalse(Long shasthyaShebikaId);

    /**
     * Find all active SS-sub-village assignments for multiple SS IDs.
     * <p>
     * This method is useful for bulk retrieval of assignments for multiple SS records.
     * </p>
     *
     * @param shasthyaShebikaIds List of Shasthya Shebika IDs.
     * @return List of active SS-sub-village assignments for the given SS IDs.
     */
    List<SsSubVillage> findByShasthyaShebikaIdInAndIsActiveTrueAndIsDeletedFalse(List<Long> shasthyaShebikaIds);

    /**
     * Find all non-deleted SS-sub-village assignments for multiple SS IDs (active and inactive).
     * <p>
     * Used to build SS responses where deactivated SS should still display the
     * (inactive) assignments they held, together with their assignment timestamps.
     * </p>
     *
     * @param shasthyaShebikaIds List of Shasthya Shebika IDs.
     * @return List of non-deleted SS-sub-village assignments for the given SS IDs.
     */
    List<SsSubVillage> findByShasthyaShebikaIdInAndIsDeletedFalse(List<Long> shasthyaShebikaIds);

    /**
     * Find all soft-deleted SS-sub-village assignments for multiple SS IDs.
     * <p>
     * Used to reconstruct the assignments a soft-deleted SS had at deletion time:
     * deleting an SS soft-deletes its assignment rows in the same transaction, so
     * rows whose {@code updatedAt} matches the SS deletion timestamp represent the
     * assignments held at deletion.
     * </p>
     *
     * @param shasthyaShebikaIds List of Shasthya Shebika IDs.
     * @return List of soft-deleted SS-sub-village assignments for the given SS IDs.
     */
    List<SsSubVillage> findByShasthyaShebikaIdInAndIsDeletedTrue(List<Long> shasthyaShebikaIds);

    /**
     * Gets only the sub-village IDs assigned to a specific SS (projection query).
     * <p>
     * This is a performance optimization that retrieves only IDs instead of full entities.
     * Used when only sub-village IDs are needed, avoiding unnecessary data loading.
     * </p>
     *
     * @param ssId The ID of the Shasthya Shebika.
     * @return List of sub-village IDs assigned to the SS.
     */
    @Query("SELECT ssv.subVillageId FROM SsSubVillage ssv " +
           "WHERE ssv.shasthyaShebikaId = :ssId " +
           "AND ssv.isActive = true AND ssv.isDeleted = false")
    List<Long> findSubVillageIdsByShasthyaShebikaId(@Param("ssId") Long ssId);

    /**
     * Gets sub-village IDs ever assigned to a specific SS that are not soft-deleted,
     * regardless of active state.
     * <p>
     * Used for display/history when SS itself is inactive.
     * </p>
     *
     * @param ssId The ID of the Shasthya Shebika.
     * @return List of sub-village IDs for the SS (active or inactive assignments).
     */
    @Query("SELECT ssv.subVillageId FROM SsSubVillage ssv " +
           "WHERE ssv.shasthyaShebikaId = :ssId " +
           "AND ssv.isDeleted = false")
    List<Long> findSubVillageIdsByShasthyaShebikaIdIncludingInactive(@Param("ssId") Long ssId);

    /**
     * Bulk soft delete SS-sub-village assignments by SS IDs.
     * <p>
     * This method performs a bulk update to soft delete all active assignments
     * for the given SS IDs. More efficient than loading entities and saving them.
     * </p>
     *
     * @param ssIds List of Shasthya Shebika IDs.
     * @param userId The ID of the user performing the update.
     * @param deletedAt Shared deletion timestamp stamped onto assignment rows
     *                  together with the SS soft-delete.
     * @return Number of records updated.
     */
    @Modifying
    @Query("UPDATE SsSubVillage ssv SET " +
           "ssv.isActive = false, " +
           "ssv.isDeleted = true, " +
           "ssv.deletedAt = :deletedAt, " +
           "ssv.effectiveTo = :deletedAt, " +
           "ssv.updatedBy = :userId, " +
           "ssv.updatedAt = :deletedAt " +
           "WHERE ssv.shasthyaShebikaId IN :ssIds " +
           "AND ssv.isDeleted = false")
    int softDeleteByShasthyaShebikaIds(@Param("ssIds") List<Long> ssIds, @Param("userId") Long userId,
            @Param("deletedAt") java.util.Date deletedAt);

    /**
     * Bulk activate or deactivate SS-sub-village assignments by SS IDs.
     * <p>
     * Used when an SS is activated or deactivated to cascade the status change
     * to its sub-village assignments. This ensures sub-villages are freed up
     * when an SS is deactivated and re-locked when an SS is reactivated.
     * Only operates on non-deleted records.
     * </p>
     * <p>
     * Deliberately always stamps "now" for both dates, with no backdating override (unlike
     * {@code assignSubVillagesToSs}/{@code updateSubVillageAssignments}, which take an explicit
     * {@code effectiveFrom}/{@code effectiveTo}): this method backs only the live SUPER_ADMIN-only
     * activate/deactivate action (see {@code ShasthyaShebikaController}), an "act now" operation
     * with no historical-backdating need. Confirmed (code review, UHIS-2539) that this path is not
     * reachable from the migration's write path - neither this repo's own code nor the
     * {@code data_migration} repo call {@code /shasthya-shebika/activate} or {@code /deactivate}
     * anywhere. If that ever changes, wire the same override through here too.
     * </p>
     *
     * @param ssIds List of Shasthya Shebika IDs.
     * @param isActive The active status to set (true to activate, false to deactivate).
     * @param userId The ID of the user performing the update.
     * @return Number of records updated.
     */
    @Modifying
    @Query("UPDATE SsSubVillage ssv SET " +
           "ssv.isActive = :isActive, " +
           "ssv.effectiveFrom = CASE WHEN :isActive = true THEN CURRENT_TIMESTAMP ELSE ssv.effectiveFrom END, " +
           "ssv.effectiveTo = CASE WHEN :isActive = false THEN CURRENT_TIMESTAMP ELSE NULL END, " +
           "ssv.updatedBy = :userId, " +
           "ssv.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE ssv.shasthyaShebikaId IN :ssIds " +
           "AND ssv.isDeleted = false")
    int activateOrDeactivateByShasthyaShebikaIds(@Param("ssIds") List<Long> ssIds, @Param("isActive") boolean isActive,
            @Param("userId") Long userId);

    /**
     * Soft-deletes all active {@code ss_sub_village} assignments whose parent Shasthya Shebika
     * is linked — via their SK (Shasthya Kormi) user — to the given health facility organization.
     * <p>
     * The join chain used is:
     * {@code ss_sub_village.shasthya_shebika_id → shasthya_shebika.shasthya_kormi_id → user_organization.user_id}
     * filtered by {@code user_organization.organization_id = :organizationId}
     * (which equals {@code health_facility.tenant_id}).
     * </p>
     * <p>
     * Called when a health facility is deactivated so that sub-villages previously assigned
     * to SS users under that facility become available for assignment in a new health facility.
     * </p>
     *
     * @param organizationId The organization ID of the health facility being deactivated
     *                       (i.e. {@code health_facility.tenant_id}).
     * @param userId         The ID of the user performing the update.
     * @return Number of records soft-deleted.
     */
    @Modifying
    @Query(value = "UPDATE ss_sub_village " +
                   "SET is_active = false, is_deleted = true, deleted_at = CURRENT_TIMESTAMP, effective_to = CURRENT_TIMESTAMP, updated_by = :userId, updated_at = CURRENT_TIMESTAMP " +
                   "WHERE id IN (" +
                   "    SELECT ssv.id FROM ss_sub_village ssv " +
                   "    INNER JOIN shasthya_shebika ss ON ssv.shasthya_shebika_id = ss.id " +
                   "    INNER JOIN user_organization uo ON ss.shasthya_kormi_id = uo.user_id " +
                   "    WHERE uo.organization_id = :organizationId " +
                   "    AND ssv.is_active = true AND ssv.is_deleted = false " +
                   "    AND ss.is_active = true AND ss.is_deleted = false" +
                   ")",
           nativeQuery = true)
    int softDeleteByHealthFacilityOrganizationId(@Param("organizationId") Long organizationId,
                                                 @Param("userId") Long userId);

    /**
     * Get SS information for multiple sub-village IDs (batch query).
     * <p>
     * Returns map of sub_village_id -> ShasthyaShebika entity (or null if not assigned).
     * Used to populate SS info in SubVillageDTO responses.
     * This method uses a batch query for performance optimization, fetching all SS
     * assignments for multiple sub-villages in a single database query.
     * </p>
     *
     * @param subVillageIds List of sub-village IDs
     * @return Map where key is sub-village ID and value is ShasthyaShebika entity
     */
    @Query("SELECT ssv.subVillageId, ss FROM SsSubVillage ssv " +
           "INNER JOIN ShasthyaShebika ss ON ssv.shasthyaShebikaId = ss.id " +
           "WHERE ssv.subVillageId IN :subVillageIds " +
           "AND ssv.isDeleted = false AND ssv.isActive = true " +
           "AND ss.isDeleted = false AND ss.isActive = true")
    List<Object[]> findShasthyaShebikaBySubVillageIdsRaw(
        @Param("subVillageIds") List<Long> subVillageIds
    );

    /**
     * Get historical (non-current) SS assignments for multiple sub-village IDs.
     * <p>
     * Returns rows that are either inactive or soft-deleted, joined to their SS, so callers
     * can surface which SS a currently-unassigned sub-village was previously assigned to.
     * Each element is {@code [subVillageId (Long), ShasthyaShebika, updatedAt (Date)]}.
     * </p>
     *
     * @param subVillageIds List of sub-village IDs.
     * @return Raw rows of historical assignments for the given sub-villages.
     */
    @Query("SELECT ssv.subVillageId, ss, ssv.updatedAt FROM SsSubVillage ssv " +
           "INNER JOIN ShasthyaShebika ss ON ssv.shasthyaShebikaId = ss.id " +
           "WHERE ssv.subVillageId IN :subVillageIds " +
           "AND (ssv.isActive = false OR ssv.isDeleted = true)")
    List<Object[]> findPreviousAssignmentsBySubVillageIdsRaw(@Param("subVillageIds") List<Long> subVillageIds);

    /**
     * Helper method to convert raw query results to Map.
     * <p>
     * This method processes the raw query results from {@link #findShasthyaShebikaBySubVillageIdsRaw(List)}
     * and converts them to a Map for efficient lookup. Returns an empty map if input is null or empty.
     * </p>
     *
     * @param subVillageIds List of sub-village IDs
     * @return Map where key is sub-village ID and value is ShasthyaShebika entity
     */
    default Map<Long, ShasthyaShebika> findShasthyaShebikaBySubVillageIds(List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return Map.of();
        }

        List<Object[]> results = findShasthyaShebikaBySubVillageIdsRaw(subVillageIds);
        return results.stream()
            .collect(Collectors.toMap(
                row -> ((Long) row[0]),  // subVillageId
                row -> ((ShasthyaShebika) row[1])  // ShasthyaShebika entity
            ));
    }

    /**
     * Gets assignment active-status for multiple sub-village IDs (batch query).
     * <p>
     * Returns a map of sub-village ID to whether it has at least one active SS assignment.
     * A sub-village is considered to have an active assignment when both the
     * {@code ss_sub_village} row and the linked {@code shasthya_shebika} row are active
     * and not soft-deleted. Sub-villages with no non-deleted assignments are omitted from the map.
     * </p>
     *
     * @param subVillageIds List of sub-village IDs
     * @return Map where key is sub-village ID and value is {@code true} if at least one active
     *         assignment exists, or {@code false} if assignments exist but all are inactive
     */
    @Query("SELECT ssv.subVillageId, ssv.isActive, ss.isActive FROM SsSubVillage ssv " +
           "INNER JOIN ShasthyaShebika ss ON ssv.shasthyaShebikaId = ss.id " +
           "WHERE ssv.subVillageId IN :subVillageIds " +
           "AND ssv.isDeleted = false AND ss.isDeleted = false")
    List<Object[]> findAssignmentStatusesBySubVillageIdsRaw(
        @Param("subVillageIds") List<Long> subVillageIds
    );

    /**
     * Helper method to convert raw assignment-status query results to a Map.
     *
     * @param subVillageIds List of sub-village IDs
     * @return Map where key is sub-village ID and value indicates whether at least one active
     *         assignment exists; sub-villages with no assignments are omitted
     */
    default Map<Long, Boolean> findHasActiveAssignmentBySubVillageIds(List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return Map.of();
        }

        List<Object[]> results = findAssignmentStatusesBySubVillageIdsRaw(subVillageIds);
        Map<Long, Boolean> activeStatusBySubVillageId = new java.util.HashMap<>();
        for (Object[] row : results) {
            Long subVillageId = (Long) row[0];
            boolean assignmentActive = Boolean.TRUE.equals(row[1]);
            boolean ssActive = Boolean.TRUE.equals(row[2]);
            boolean isFullyActive = assignmentActive && ssActive;
            activeStatusBySubVillageId.merge(subVillageId, isFullyActive, (existing, current) -> existing || current);
        }
        return activeStatusBySubVillageId;
    }

    /**
     * Snapshots of the assignment rows the bulk updates in this repository will touch, taken
     * first so the old values can be written to {@code audit_log} (UHIS-1526).
     * Columns: id, isActive, isDeleted.
     */
    @Query("SELECT ssv.id, ssv.isActive, ssv.isDeleted FROM SsSubVillage ssv " +
           "WHERE ssv.shasthyaShebikaId IN :ssIds AND ssv.isDeleted = false")
    List<Object[]> findAuditStateByShasthyaShebikaIds(@Param("ssIds") List<Long> ssIds);

    /** Same snapshot for the rows {@code softDeleteByHealthFacilityOrganizationId} will touch. */
    @Query(value = "SELECT ssv.id, ssv.is_active, ssv.is_deleted FROM ss_sub_village ssv " +
                   "INNER JOIN shasthya_shebika ss ON ssv.shasthya_shebika_id = ss.id " +
                   "INNER JOIN user_organization uo ON ss.shasthya_kormi_id = uo.user_id " +
                   "WHERE uo.organization_id = :organizationId " +
                   "AND ssv.is_active = true AND ssv.is_deleted = false " +
                   "AND ss.is_active = true AND ss.is_deleted = false",
           nativeQuery = true)
    List<Object[]> findAuditStateByHealthFacilityOrganizationId(@Param("organizationId") Long organizationId);
}

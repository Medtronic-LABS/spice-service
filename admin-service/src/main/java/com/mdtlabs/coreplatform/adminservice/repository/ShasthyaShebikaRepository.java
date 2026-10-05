package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;

/**
 * <p>
 * This is the repository class for communicating between server side and
 * database. This class is used to perform all the Shasthya Shebika module actions in database.
 * In query annotation (nativeQuery = true) the below query performs like SQL.
 * Otherwise, it performs like HQL (default value for nativeQuery is FALSE).
 * </p>
 * <p>
 * Foreign Key Relationship:
 * - shasthya_shebika.shasthya_kormi_id → user.id (ON DELETE RESTRICT)
 * - Ensures that shasthyaKormiId always references a valid user
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@Repository
public interface ShasthyaShebikaRepository extends JpaRepository<ShasthyaShebika, Long> {

    /**
     * Finds all active Shasthya Shebika records assigned to a specific Shastiya Kormi user.
     * <p>
     * This method retrieves all SS records that are assigned to the given SK user ID,
     * ensuring they are active and not deleted.
     * </p>
     *
     * @param shasthyaKormiId The ID of the Shastiya Kormi user (must be valid user.id due to FK constraint).
     * @return A list of ShasthyaShebika entities assigned to the SK user.
     */
    List<ShasthyaShebika> findByShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse(Long shasthyaKormiId);

    /**
     * Finds all active Shasthya Shebika records assigned to multiple Shastiya Kormi users.
     * <p>
     * This method retrieves all SS records that are assigned to any of the given SK user IDs,
     * ensuring they are active and not deleted. Useful for bulk retrieval.
     * </p>
     *
     * @param shasthyaKormiIds List of Shastiya Kormi user IDs (must be valid user.id values due to FK constraint).
     * @return A list of ShasthyaShebika entities assigned to the SK users.
     */
    List<ShasthyaShebika> findByShasthyaKormiIdInAndIsActiveTrueAndIsDeletedFalse(List<Long> shasthyaKormiIds);

    /**
     * Finds all non-deleted Shasthya Shebika records assigned to multiple Shastiya Kormi users
     * regardless of active state.
     *
     * @param shasthyaKormiIds List of SK user IDs.
     * @return A list of SS entities (active and inactive) for the SK users.
     */
    List<ShasthyaShebika> findByShasthyaKormiIdInAndIsDeletedFalse(List<Long> shasthyaKormiIds);

    /**
     * Finds all soft-deleted Shasthya Shebika records assigned to multiple Shastiya Kormi users.
     * <p>
     * Used to show removed SS (with their assignments at deletion time) when deleted
     * records are explicitly requested via {@code includeDeleted=true}.
     * </p>
     *
     * @param shasthyaKormiIds List of SK user IDs.
     * @return A list of soft-deleted SS entities for the SK users.
     */
    List<ShasthyaShebika> findByShasthyaKormiIdInAndIsDeletedTrue(List<Long> shasthyaKormiIds);

    /**
     * Checks if a specific SS ID is already assigned to a specific SK user.
     * <p>
     * This method is used for validation to ensure that the same SS ID is not assigned
     * to the same SK user twice. The unique constraint at database level (partial unique index)
     * also enforces this, but this method provides application-level validation.
     * </p>
     *
     * @param ssId The SS ID to check (e.g., "SS01", "SS02").
     * @param shasthyaKormiId The ID of the Shastiya Kormi user (must be valid user.id due to FK constraint).
     * @return An Optional containing the ShasthyaShebika if found, empty otherwise.
     */
    Optional<ShasthyaShebika> findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse(
            String ssId, Long shasthyaKormiId);

    /**
     * Active SS rows for this SK and ss_id, excluding given entity ids (e.g. rows being deactivated in the same request).
     */
    @Query("SELECT ss FROM ShasthyaShebika ss WHERE ss.ssId = :ssId AND ss.shasthyaKormiId = :kormiId "
            + "AND ss.isActive = true AND ss.isDeleted = false AND ss.id NOT IN :excludeIds")
    List<ShasthyaShebika> findActiveBySsIdAndKormiExcludingIds(@Param("ssId") String ssId,
            @Param("kormiId") Long kormiId, @Param("excludeIds") Collection<Long> excludeIds);

    /**
     * Finds a Shasthya Shebika record by its ID, ensuring it is active and not deleted.
     * <p>
     * This method is used to retrieve a specific SS record while ensuring it is currently active.
     * </p>
     *
     * @param id The unique identifier of the ShasthyaShebika entity.
     * @return The ShasthyaShebika entity if found and active, null otherwise.
     */
    ShasthyaShebika findByIdAndIsActiveTrueAndIsDeletedFalse(Long id);

    /**
     * Finds all Shasthya Shebika records by their IDs, ensuring they are active and not deleted.
     * <p>
     * This method is useful for bulk retrieval of SS records by their IDs.
     * </p>
     *
     * @param ids List of Shasthya Shebika IDs.
     * @return A list of ShasthyaShebika entities matching the provided IDs.
     */
    List<ShasthyaShebika> findByIdInAndIsActiveTrueAndIsDeletedFalse(List<Long> ids);

    /**
     * Finds Shasthya Shebika records by IDs that are not soft-deleted (any active state).
     * <p>
     * Used when updating SS from the Kormi-with-Shebikas flow, including activation/deactivation.
     * </p>
     *
     * @param ids Entity IDs.
     * @return Matching SS rows (not deleted).
     */
    List<ShasthyaShebika> findByIdInAndIsDeletedFalse(List<Long> ids);

    /**
     * Bulk soft delete Shasthya Shebika records by IDs.
     * <p>
     * This method performs a bulk update to soft delete all active SS records
     * for the given IDs. More efficient than loading entities and saving them.
     * </p>
     *
     * @param ids List of Shasthya Shebika IDs.
     * @param userId The ID of the user performing the update.
     * @param deletedAt Shared deletion timestamp stamped onto SS and assignment rows
     *                  so history can be reconstructed by exact {@code updatedAt} match.
     * @return Number of records updated.
     */
    @Modifying
    @Query("UPDATE ShasthyaShebika ss SET " +
           "ss.isActive = false, " +
           "ss.isDeleted = true, " +
           "ss.updatedBy = :userId, " +
           "ss.updatedAt = :deletedAt " +
           "WHERE ss.id IN :ids " +
           "AND ss.isDeleted = false")
    int softDeleteByIds(@Param("ids") List<Long> ids, @Param("userId") Long userId,
            @Param("deletedAt") java.util.Date deletedAt);

    /**
     * Bulk activate or deactivate Shasthya Shebika records by IDs.
     * <p>
     * This method performs a bulk update to set the active status of SS records.
     * Unlike soft delete, this preserves the records for potential reactivation.
     * Only operates on non-deleted records.
     * </p>
     *
     * @param ids List of Shasthya Shebika IDs.
     * @param isActive The active status to set (true to activate, false to deactivate).
     * @param userId The ID of the user performing the update.
     * @return Number of records updated.
     */
    @Modifying
    @Query("UPDATE ShasthyaShebika ss SET " +
           "ss.isActive = :isActive, " +
           "ss.updatedBy = :userId, " +
           "ss.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE ss.id IN :ids " +
           "AND ss.isDeleted = false")
    int activateOrDeactivateByIds(@Param("ids") List<Long> ids, @Param("isActive") boolean isActive,
            @Param("userId") Long userId);

    /**
     * Snapshot of the rows the bulk updates above will touch, taken first so the old values
     * can be written to {@code audit_log} (UHIS-1526). Columns: id, isActive, isDeleted.
     */
    @Query("SELECT ss.id, ss.isActive, ss.isDeleted FROM ShasthyaShebika ss " +
           "WHERE ss.id IN :ids AND ss.isDeleted = false")
    List<Object[]> findAuditStateByIds(@Param("ids") List<Long> ids);
}

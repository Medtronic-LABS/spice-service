package com.mdtlabs.coreplatform.adminservice.shasthyashebika.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is an interface class for Shasthya Shebika module. You can implement this class in any
 * class to provide SS management functionality.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
public interface ShasthyaShebikaService {

    /**
     * <p>
     * Creates a new Shasthya Shebika (SS) with sub-village assignments.
     * The shasthyaKormiId in assignmentDTO must reference a valid user.id from the user table
     * (enforced by foreign key constraint).
     * </p>
     *
     * @param assignmentDTO The DTO containing SS details and sub-village IDs to assign.
     *                      shasthyaKormiId must be a valid user.id.
     * @return ShasthyaShebikaDTO with created SS details including assigned sub-villages.
     * @throws DataNotFoundException if the shasthyaKormiId doesn't exist in user table.
     * @throws DataConflictException if SS ID is already assigned to this SK user or sub-villages are unavailable.
     */
    ShasthyaShebikaDTO createShasthyaShebika(ShasthyaShebikaAssignmentDTO assignmentDTO);

    /**
     * <p>
     * Updates an existing Shasthya Shebika (SS) and its sub-village assignments.
     * The shasthyaKormiId in assignmentDTO must reference a valid user.id from the user table
     * (enforced by foreign key constraint).
     * </p>
     *
     * @param id The ID of the SS to update.
     * @param assignmentDTO The DTO containing updated SS details and sub-village IDs.
     *                      shasthyaKormiId must be a valid user.id.
     * @return ShasthyaShebikaDTO with updated SS details including assigned sub-villages.
     * @throws DataNotFoundException if SS not found or shasthyaKormiId doesn't exist in user table.
     * @throws DataConflictException if new SS ID/SK user combination conflicts or sub-villages are unavailable.
     */
    ShasthyaShebikaDTO updateShasthyaShebika(Long id, ShasthyaShebikaAssignmentDTO assignmentDTO);

    /**
     * <p>
     * Gets all Shasthya Shebikas (SS) assigned to the given Shastiya Kormi (SK) user IDs,
     * grouped by SK user ID.
     * </p>
     *
     * @param shasthyaKormiIds List of Shastiya Kormi user IDs (must be valid user.id values).
     * @return Map where key is SK user ID and value is list of SS DTOs assigned to that SK.
     */
    Map<Long, List<ShasthyaShebikaDTO>> getByShasthyaKormiIdList(List<Long> shasthyaKormiIds);

    /**
     * <p>
     * Gets all Shasthya Shebikas (SS) assigned to the given Shastiya Kormi (SK) user IDs,
     * grouped by SK user ID, optionally including soft-deleted SS records.
     * </p>
     * <p>
     * When {@code includeDeleted} is {@code true}, soft-deleted SS are appended after the
     * non-deleted ones with {@code isDeleted}, {@code deletedAt} and {@code deletedByName}
     * populated, and their sub-villages reflect the assignments held at deletion time.
     * </p>
     *
     * @param shasthyaKormiIds List of Shastiya Kormi user IDs (must be valid user.id values).
     * @param includeDeleted   Whether to include soft-deleted SS records.
     * @return Map where key is SK user ID and value is list of SS DTOs assigned to that SK.
     */
    Map<Long, List<ShasthyaShebikaDTO>> getByShasthyaKormiIdList(List<Long> shasthyaKormiIds, boolean includeDeleted);

    /**
     * <p>
     * Gets all Shasthya Shebikas (SS) assigned to a single Shastiya Kormi (SK) user.
     * </p>
     *
     * @param shasthyaKormiId The Shastiya Kormi user ID (must be valid user.id value).
     * @return List of SS DTOs assigned to the SK user.
     */
    List<ShasthyaShebikaDTO> getByShasthyaKormiId(Long shasthyaKormiId);

    /**
     * <p>
     * Gets all sub-villages assigned to a specific Shasthya Shebika (SS).
     * </p>
     *
     * @param ssId The ID of the Shasthya Shebika.
     * @return List of SubVillageDTO objects assigned to the SS.
     */
    List<SubVillageDTO> getSubVillagesBySsId(Long ssId);

    /**
     * <p>
     * Removes (soft deletes) one or more Shasthya Shebikas (SS).
     * This also releases the sub-village assignments, making them available for reassignment.
     * </p>
     *
     * @param ssIds List of SS IDs to remove.
     */
    void removeShasthyaShebika(List<Long> ssIds);

    /**
     * <p>
     * Removes (soft deletes) every Shasthya Shebika (SS) currently assigned to the given
     * Shastiya Kormi (SK) user, together with their sub-village assignments. Called when an
     * SK user is deleted, so the SK's SS do not keep sub-villages locked once the SK no
     * longer exists. A no-op if the SK has no non-deleted SS.
     * </p>
     *
     * @param shasthyaKormiId The ID of the Shastiya Kormi user whose SS are being removed.
     */
    void removeShasthyaShebikasByKormiId(Long shasthyaKormiId);

    /**
     * <p>
     * Activates or deactivates one or more Shasthya Shebikas (SS).
     * When deactivated, the SS and its sub-village assignments are set inactive,
     * freeing the sub-villages for reassignment. When activated, the SS and its
     * sub-village assignments are restored to active status.
     * </p>
     *
     * @param ids      List of SS IDs to activate or deactivate.
     * @param isActive {@code true} to activate, {@code false} to deactivate.
     * @throws DataNotFoundException if any id is not found, deleted, or not in the selected tenant when tenant context is present.
     */
    void activateOrDeactivateShasthyaShebika(List<Long> ids, boolean isActive);

    /**
     * <p>
     * Creates or updates a Shasthya Kormi user and their Shasthya Shebikas in a single call.
     * If {@code request.shasthyaKormi.getId()} is null, creates the user (with role ShasthyaKormi) then creates
     * each shebika. If id is present, updates the user then syncs shebikas: add new rows, update existing by id,
     * and {@code deactivate} (not soft-delete) any existing shebika for this Kormi not in the payload.
     * </p>
     * <p>
     * Each shebika item may include {@code isActive} ({@code true} / {@code false}) to activate or deactivate;
     * when omitted on update, the activation flag is unchanged; on create, new rows default to active unless
     * {@code false} is sent. Updates are applied before creates so a deactivated {@code ssId} can be reused
     * in the same request.
     * </p>
     *
     * @param request Combined request with Shasthya Kormi user details and list of shebika items.
     * @return Response with saved Kormi user and list of Shasthya Shebika DTOs.
     */
    ShasthyaKormiWithShebikasResponseDTO createOrUpdateKormiWithShebikas(ShasthyaKormiWithShebikasRequestDTO request);

    /**
     * <p>
     * Validates if a specific SS ID is available for assignment to a specific SK user.
     * An SS ID is available if it hasn't been assigned to the same SK user before.
     * </p>
     *
     * @param ssId The SS ID to check (e.g., "SS01", "SS02").
     * @param shasthyaKormiId The Shastiya Kormi user ID (must be valid user.id).
     * @return true if the SS ID is available for this SK user, false otherwise.
     */
    boolean isSsIdAvailableForSk(String ssId, Long shasthyaKormiId);

    /**
     * <p>
     * Validates which sub-villages from the given list are unavailable for assignment
     * (i.e., already assigned to another SS).
     * </p>
     *
     * @param subVillageIds List of sub-village IDs to check.
     * @return List of sub-village IDs that are unavailable (already assigned to another SS).
     */
    List<Long> getUnavailableSubVillageIds(List<Long> subVillageIds);

    /**
     * <p>
     * Checks if a specific sub-village is available for assignment to an SS.
     * A sub-village is available if it's not currently assigned to any active SS.
     * </p>
     *
     * @param subVillageId The sub-village ID to check.
     * @return true if the sub-village is available, false if already assigned to another SS.
     */
    boolean isSubVillageAvailable(Long subVillageId);

    /**
     * <p>
     * Soft-deletes all active ss_sub_village assignments for every Shasthya Shebika
     * that belongs to the given health facility tenant. Called when a health facility
     * is deactivated so that its sub-villages become available for assignment in a
     * new health facility.
     * </p>
     *
     * @param tenantId The tenant ID of the health facility being deactivated.
     */
    void clearSubVillageAssignmentsByTenantId(Long tenantId);

    /**
     * Resolves Shasthya Shebika names by id in one query. Removed (soft-deleted) SS are included so historical
     * member records still show a name; unknown ids are omitted.
     *
     * @param ids Shasthya Shebika ids
     * @return id to name
     */
    Map<Long, String> getNamesByIds(List<Long> ids);
}

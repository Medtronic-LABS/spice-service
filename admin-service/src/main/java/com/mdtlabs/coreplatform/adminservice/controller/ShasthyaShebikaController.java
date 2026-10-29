package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.ApiResponse;
import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasResponseDTO;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;

/**
 * <p>
 * The ShasthyaShebikaController class handles all REST API requests related to Shasthya Shebika (SS)
 * management, including creation, updates, retrieval, activation/deactivation, and soft removal of SS records.
 * {@code PUT /remove} soft-deletes SS rows (deleted + inactive flags); {@code PUT /deactivate}
 * sets {@code isActive} false and frees sub-villages for reuse, and {@code PUT /activate} restores an SS and its assignments.
 * It also manages sub-village assignments for each SS.
 * </p>
 * <p>
 * Security: Endpoints are protected by role-based access control enforced through the
 * {@code api_role_permission} table (not {@code @PreAuthorize} annotations). The permission
 * mappings are as follows:
 * </p>
 * <ul>
 *   <li>POST /shasthya-shebika/create — SUPER_ADMIN</li>
 *   <li>PUT  /shasthya-shebika/update/{id} — SUPER_ADMIN</li>
 *   <li>PUT  /shasthya-shebika/remove — SUPER_ADMIN (soft delete)</li>
 *   <li>PUT  /shasthya-shebika/remove-by-shasthya-kormi-id/{id} — SUPER_ADMIN, REGION_ADMIN, SHASTIYA_KORMI (soft delete, called from SK deletion)</li>
 *   <li>PUT  /shasthya-shebika/deactivate — SUPER_ADMIN</li>
 *   <li>PUT  /shasthya-shebika/activate — SUPER_ADMIN</li>
 *   <li>POST /shasthya-shebika/kormi-with-shebikas — SUPER_ADMIN (create Kormi + shebikas)</li>
 *   <li>PUT  /shasthya-shebika/kormi-with-shebikas — SUPER_ADMIN (update Kormi + sync shebikas; omitted SS are deactivated)</li>
 *   <li>POST /shasthya-shebika/by-shasthya-kormi-id — SUPER_ADMIN, SHASTIYA_KORMI</li>
 *   <li>GET  /shasthya-shebika/{id}/sub-villages — SUPER_ADMIN, SHASTIYA_KORMI</li>
 * </ul>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@RestController
@RequestMapping("/shasthya-shebika")
public class ShasthyaShebikaController {

    private static final String SHASTHYA_SHEBIKAS_LABEL = " Shasthya Shebikas";

    private final ShasthyaShebikaService shasthyaShebikaService;

    public ShasthyaShebikaController(ShasthyaShebikaService shasthyaShebikaService) {
        this.shasthyaShebikaService = shasthyaShebikaService;
    }

    /**
     * Creates a new Shasthya Shebika (SS) with sub-village assignments.
     * <p>
     * This endpoint allows SUPER_ADMIN to create a new SS record along with assigning
     * multiple sub-villages to the SS. The SS ID must be unique for the given Shasthya Kormi (SK).
     * Sub-villages must be available (not already assigned to another SS).
     * </p>
     * <p>
     * Validations:
     * - shasthyaKormiId must reference a valid user in the user table (enforced by FK constraint)
     * - SS ID must be in format SS01-SS50
     * - SS ID must be unique per SK user
     * - Sub-villages must exist and not be assigned to another SS
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param assignmentDTO The DTO containing SS details (name, phone, SS ID, SK user ID)
     *                      and list of sub-village IDs to assign.
     *                      shasthyaKormiId must be a valid user.id from the user table.
     * @return An {@link ApiResponse} containing the created {@link ShasthyaShebikaDTO}
     *         with assigned sub-villages and HTTP status CREATED.
     */
    @PostMapping("/create")
    public ApiResponse<ShasthyaShebikaDTO> createShasthyaShebika(
            @Valid @RequestBody ShasthyaShebikaAssignmentDTO assignmentDTO) {
        Logger.logInfo("Creating Shasthya Shebika with SS ID: " + assignmentDTO.getSsId() 
                + " for Shasthya Kormi ID: " + assignmentDTO.getShasthyaKormiId());
        try {
            ShasthyaShebikaDTO result = shasthyaShebikaService.createShasthyaShebika(assignmentDTO);
            Logger.logInfo("Successfully created Shasthya Shebika with ID: " + result.getId());
            return new ApiResponse<>(SuccessCode.USER_SAVE, result, HttpStatus.CREATED);
        } catch (Exception e) {
            Logger.logError("Error creating Shasthya Shebika", e);
            throw e;
        }
    }

    /**
     * Creates or updates a Shasthya Kormi user and their Shasthya Shebikas in a single API call.
     * <p>
     * POST: When {@code shasthyaKormi.id} is null, creates a new user with role Shasthya Kormi (client must set
     * {@code roleIds} for SHASTIYA_KORMI in the user payload), then creates each Shasthya Shebika in the list.
     * PUT: When {@code shasthyaKormi.id} is present, updates that user and syncs shebikas: items with {@code id}
     * are updated, items without {@code id} are created, and any existing shebika for this Kormi not in the list
     * are soft-deleted.
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param request Combined payload: Shasthya Kormi user (UserRequestDTO) and list of shebika items.
     * @return ApiResponse with saved Kormi user and list of Shasthya Shebika DTOs.
     */
    @PostMapping("/kormi-with-shebikas")
    public ApiResponse<ShasthyaKormiWithShebikasResponseDTO> createKormiWithShebikas(
            @Valid @RequestBody ShasthyaKormiWithShebikasRequestDTO request) {
        Logger.logInfo("Creating/updating Shasthya Kormi with shebikas (POST)");
        try {
            ShasthyaKormiWithShebikasResponseDTO result = shasthyaShebikaService.createOrUpdateKormiWithShebikas(request);
            boolean isUpdate = request.getShasthyaKormi().getId() != null;
            return new ApiResponse<>(isUpdate ? SuccessCode.USER_UPDATE : SuccessCode.USER_SAVE, result,
                    isUpdate ? HttpStatus.OK : HttpStatus.CREATED);
        } catch (Exception e) {
            Logger.logError("Error creating/updating Kormi with shebikas", e);
            throw e;
        }
    }

    /**
     * Updates a Shasthya Kormi user and their Shasthya Shebikas (same semantics as POST when id is present).
     * <p>
     * When {@code shasthyaKormi.id} is present: updates the user and syncs shebikas (add/update/deactivate).
     * When {@code shasthyaKormi.id} is null: creates new Kormi user and shebikas (same as POST).
     * Each shebika may include {@code active} to activate or deactivate; updates run before creates so an {@code ssId}
     * can be reused after deactivation in the same request.
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param request Combined payload: Shasthya Kormi user and list of shebika items.
     * @return ApiResponse with saved Kormi user and list of Shasthya Shebika DTOs.
     */
    @PutMapping("/kormi-with-shebikas")
    public ApiResponse<ShasthyaKormiWithShebikasResponseDTO> updateKormiWithShebikas(
            @Valid @RequestBody ShasthyaKormiWithShebikasRequestDTO request) {
        Logger.logInfo("Creating/updating Shasthya Kormi with shebikas (PUT)");
        try {
            ShasthyaKormiWithShebikasResponseDTO result = shasthyaShebikaService.createOrUpdateKormiWithShebikas(request);
            return new ApiResponse<>(SuccessCode.USER_UPDATE, result, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error creating/updating Kormi with shebikas", e);
            throw e;
        }
    }

    /**
     * Updates an existing Shasthya Shebika (SS) and reassigns sub-villages.
     * <p>
     * This endpoint allows SUPER_ADMIN to update SS details including name, phone number,
     * SS ID, and associated sub-villages. The update operation will:
     * - Update the basic SS information
     * - Remove sub-villages that are no longer in the assignment list
     * - Add newly assigned sub-villages
     * - Keep existing sub-villages that remain in the assignment list
     * </p>
     * <p>
     * Validations:
     * - shasthyaKormiId must reference a valid user in the user table (enforced by FK constraint)
     * - SS ID must be in format SS01-SS50
     * - If SS ID or SK user ID is changed, the new combination must be unique
     * - Sub-villages must exist and not be assigned to another SS
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param id            The unique identifier of the SS to update.
     * @param assignmentDTO The DTO containing updated SS details and new sub-village assignments.
     *                      shasthyaKormiId must be a valid user.id from the user table.
     * @return An {@link ApiResponse} containing the updated {@link ShasthyaShebikaDTO}
     *         with current sub-village assignments and HTTP status OK.
     */
    @PutMapping("/update/{id}")
    public ApiResponse<ShasthyaShebikaDTO> updateShasthyaShebika(
            @PathVariable("id") Long id,
            @Valid @RequestBody ShasthyaShebikaAssignmentDTO assignmentDTO) {
        Logger.logInfo("Updating Shasthya Shebika with ID: " + id 
                + " for Shasthya Kormi ID: " + assignmentDTO.getShasthyaKormiId());
        try {
            ShasthyaShebikaDTO result = shasthyaShebikaService.updateShasthyaShebika(id, assignmentDTO);
            Logger.logInfo("Successfully updated Shasthya Shebika with ID: " + id);
            return new ApiResponse<>(SuccessCode.USER_UPDATE, result, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error updating Shasthya Shebika with ID: " + id, e);
            throw e;
        }
    }

    /**
     * Shasthya Shebika names for the given ids (used for member cards in Member Transfer search).
     *
     * @param ids SS ids
     * @return map of id to name; unknown ids omitted
     */
    @PostMapping("/names-by-ids")
    public Map<Long, String> getNamesByIds(@RequestBody List<Long> ids) {
        return shasthyaShebikaService.getNamesByIds(ids);
    }

    /**
     * Retrieves all Shasthya Shebikas (SS) assigned to the given Shasthya Kormi (SK) user IDs.
     * <p>
     * This endpoint allows batch retrieval of SS records for multiple SK users.
     * Results are grouped by SK user ID, making it easy to see which SS are assigned to each SK.
     * Each SS includes its assigned sub-villages.
     * </p>
     * <p>
     * Use case: When an SK logs in or when displaying a list of SS for multiple SK users.
     * </p>
     * <p>
     * Access: SUPER_ADMIN, SHASTIYA_KORMI
     * </p>
     *
     * @param shasthyaKormiIds List of Shasthya Kormi user IDs to fetch SS for.
     * @return An {@link ApiResponse} containing a Map where:
     *         - Key: SK user ID (Long)
     *         - Value: List of {@link ShasthyaShebikaDTO} assigned to that SK
     *         Returns empty list for SK users with no assigned SS.
     */
    @PostMapping("/by-shasthya-kormi-id")
    public ApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> getByShasthyaKormiId(
            @RequestBody List<Long> shasthyaKormiIds,
            @RequestParam(value = "includeDeleted", required = false, defaultValue = "false") boolean includeDeleted) {
        if (shasthyaKormiIds == null || shasthyaKormiIds.isEmpty()) {
            throw new com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException(1011,
                    "Shasthya Kormi IDs list cannot be null or empty");
        }
        Logger.logInfo("Getting Shasthya Shebikas for Shasthya Kormi IDs: " + shasthyaKormiIds
                + ", includeDeleted: " + includeDeleted);
        try {
            Map<Long, List<ShasthyaShebikaDTO>> result =
                    shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds, includeDeleted);
            Logger.logInfo("Successfully retrieved Shasthya Shebikas for " + shasthyaKormiIds.size() + " Kormi IDs");
            return new ApiResponse<>(SuccessCode.GET_USERS, result, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error retrieving Shasthya Shebikas by Kormi IDs", e);
            throw e;
        }
    }

    /**
     * Retrieves all Shasthya Shebikas (SS) assigned to a single Shasthya Kormi (SK) user.
     * <p>
     * This endpoint returns a list of SS assigned to the specified SK user.
     * Each SS includes its assigned sub-villages.
     * </p>
     * <p>
     * Use case: When an SK logs in and needs to see their assigned SS for the static data API.
     * </p>
     * <p>
     * Access: SUPER_ADMIN, SHASTIYA_KORMI
     * </p>
     *
     * @param id The unique identifier of the Shasthya Kormi user.
     * @return A list of {@link ShasthyaShebikaDTO} assigned to the SK user.
     *         Returns empty list if no SS are assigned.
     */
    @GetMapping("/by-shasthya-kormi-id/{id}")
    public List<ShasthyaShebikaDTO> getByShasthyaKormiId(@PathVariable("id") Long id) {
        if (id == null) {
            throw new com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException(1011, 
                    "Shasthya Kormi ID cannot be null");
        }
        Logger.logInfo("Getting Shasthya Shebikas for Shasthya Kormi ID: " + id);
        try {
            List<ShasthyaShebikaDTO> result = shasthyaShebikaService.getByShasthyaKormiId(id);
            Logger.logInfo("Successfully retrieved " + result.size() + " Shasthya Shebikas for Kormi ID: " + id);
            return result;
        } catch (Exception e) {
            Logger.logError("Error retrieving Shasthya Shebikas for Kormi ID: " + id, e);
            throw e;
        }
    }

    /**
     * Retrieves all sub-villages assigned to a specific Shasthya Shebika (SS).
     * <p>
     * This endpoint returns detailed information about all sub-villages currently assigned
     * to the specified SS. This is useful for:
     * - Displaying SS coverage area
     * - Validating sub-village assignments
     * - Generating reports on SS workload
     * </p>
     * <p>
     * Access: SUPER_ADMIN, SHASTIYA_KORMI
     * </p>
     *
     * @param id The unique identifier of the Shasthya Shebika.
     * @return An {@link ApiResponse} containing a list of {@link SubVillageDTO}
     *         representing all sub-villages assigned to the SS.
     *         Returns empty list if no sub-villages are assigned.
     */
    @GetMapping("/{id}/sub-villages")
    public ApiResponse<List<SubVillageDTO>> getSubVillagesBySsId(@PathVariable("id") Long id) {
        if (id == null) {
            throw new com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException(1011, 
                    "Shasthya Shebika ID cannot be null");
        }
        Logger.logInfo("Getting sub-villages for Shasthya Shebika ID: " + id);
        try {
            List<SubVillageDTO> result = shasthyaShebikaService.getSubVillagesBySsId(id);
            Logger.logInfo("Successfully retrieved " + result.size() + " sub-villages for SS ID: " + id);
            return new ApiResponse<>(SuccessCode.GET_VILLAGE_LIST, result, 
                    Long.valueOf(result.size()), HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error retrieving sub-villages for SS ID: " + id, e);
            throw e;
        }
    }

    /**
     * Removes (soft deletes) one or more Shasthya Shebikas (SS).
     * <p>
     * This endpoint performs a soft delete operation on the specified SS records by setting
     * their active flag to false and deleted flag to true. The operation also:
     * - Soft deletes all sub-village assignments for the removed SS
     * - Makes the sub-villages available for reassignment to other SS
     * - Preserves historical data for auditing purposes
     * </p>
     * <p>
     * Note: This is a soft delete - records are not physically removed from the database.
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param ssIds List of SS IDs to remove (soft delete).
     * @return An {@link ApiResponse} with HTTP status OK indicating successful deletion.
     */
    @PutMapping("/remove")
    public ApiResponse<Void> removeShasthyaShebika(@RequestBody List<Long> ssIds) {
        if (ssIds == null || ssIds.isEmpty()) {
            throw new BadRequestException(1011,
                    "Shasthya Shebika IDs list cannot be null or empty");
        }
        Logger.logInfo("Removing Shasthya Shebikas with IDs: " + ssIds);
        try {
            shasthyaShebikaService.removeShasthyaShebika(ssIds);
            Logger.logInfo("Successfully removed " + ssIds.size() + SHASTHYA_SHEBIKAS_LABEL);
            return new ApiResponse<>(SuccessCode.USER_DELETE, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error removing Shasthya Shebikas", e);
            throw e;
        }
    }

    /**
     * Removes (soft deletes) every Shasthya Shebika (SS) assigned to a Shasthya Kormi (SK) user.
     * <p>
     * Called by user-service as part of SK user deletion, so the SK's SS (and their
     * sub-village assignments) are soft-deleted in the same operation. This endpoint must
     * succeed for the SK deletion to be considered successful — the caller treats any failure
     * here as a failure of the whole SK deletion (no partial state, no automatic retry).
     * </p>
     * <p>
     * Access: SUPER_ADMIN, REGION_ADMIN, SHASTIYA_KORMI (mirrors /shasthya-shebika/create; the
     * forwarded caller token must already carry one of these roles to pass the gateway check)
     * </p>
     *
     * @param id The ID of the Shasthya Kormi user whose SS are being removed.
     * @return An {@link ApiResponse} with HTTP status OK indicating successful removal.
     */
    @PutMapping("/remove-by-shasthya-kormi-id/{id}")
    public ApiResponse<Void> removeShasthyaShebikasByKormiId(@PathVariable("id") Long id) {
        if (id == null) {
            throw new BadRequestException(1011, "Shasthya Kormi ID cannot be null");
        }
        Logger.logInfo("Removing Shasthya Shebikas for Shasthya Kormi ID: " + id);
        try {
            shasthyaShebikaService.removeShasthyaShebikasByKormiId(id);
            Logger.logInfo("Successfully removed Shasthya Shebikas for Shasthya Kormi ID: " + id);
            return new ApiResponse<>(SuccessCode.USER_DELETE, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error removing Shasthya Shebikas for Shasthya Kormi ID: " + id, e);
            throw e;
        }
    }

    /**
     * Deactivates one or more Shasthya Shebika (SS) users.
     * <p>
     * This endpoint sets the {@code isActive} flag to {@code false} for each specified SS
     * and cascades the deactivation to their sub-village assignments, freeing those
     * sub-villages for reassignment. Unlike removal, deactivated records can be reactivated.
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param ssIds List of SS IDs to deactivate.
     * @return An {@link ApiResponse} with HTTP status OK indicating successful deactivation.
     */
    @PutMapping("/deactivate")
    public ApiResponse<Void> deactivateShasthyaShebika(@RequestBody List<Long> ssIds) {
        if (ssIds == null || ssIds.isEmpty()) {
            throw new BadRequestException(1011,
                    "Shasthya Shebika IDs list cannot be null or empty");
        }
        Logger.logInfo("Deactivating Shasthya Shebikas with IDs: " + ssIds);
        try {
            shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ssIds, false);
            Logger.logInfo("Successfully deactivated " + ssIds.size() + SHASTHYA_SHEBIKAS_LABEL);
            return new ApiResponse<>(SuccessCode.SS_DEACTIVATE, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error deactivating Shasthya Shebikas", e);
            throw e;
        }
    }

    /**
     * Activates one or more Shasthya Shebika (SS) users.
     * <p>
     * This endpoint sets the {@code isActive} flag to {@code true} for each specified SS
     * and cascades the activation to their sub-village assignments, re-locking those
     * sub-villages so they are no longer available for reassignment to other SS.
     * </p>
     * <p>
     * Access: SUPER_ADMIN only
     * </p>
     *
     * @param ssIds List of SS IDs to activate.
     * @return An {@link ApiResponse} with HTTP status OK indicating successful activation.
     */
    @PutMapping("/activate")
    public ApiResponse<Void> activateShasthyaShebika(@RequestBody List<Long> ssIds) {
        if (ssIds == null || ssIds.isEmpty()) {
            throw new BadRequestException(1011,
                    "Shasthya Shebika IDs list cannot be null or empty");
        }
        Logger.logInfo("Activating Shasthya Shebikas with IDs: " + ssIds);
        try {
            shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ssIds, true);
            Logger.logInfo("Successfully activated " + ssIds.size() + SHASTHYA_SHEBIKAS_LABEL);
            return new ApiResponse<>(SuccessCode.SS_ACTIVATE, HttpStatus.OK);
        } catch (Exception e) {
            Logger.logError("Error activating Shasthya Shebikas", e);
            throw e;
        }
    }
}

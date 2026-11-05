package com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import feign.FeignException;
import org.modelmapper.ModelMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaShebikaItemDTO;
import com.mdtlabs.coreplatform.adminservice.repository.ShasthyaShebikaRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SsSubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.audit.BulkAuditLogger;
import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SsSubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

/**
 * <p>
 * This service class contains all the business logic for Shasthya Shebika (SS) module
 * and performs all SS operations including CRUD and sub-village assignment management.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@Service
public class ShasthyaShebikaServiceImpl implements ShasthyaShebikaService {

    private static final String SHASTIYA_KORMI = "SHASTIYA_KORMI";
    private static final Pattern SS_ID_PATTERN = Pattern.compile("^SS(0[1-9]|[1-4][0-9]|50)$");

    private final ShasthyaShebikaRepository shasthyaShebikaRepository;
    private final SsSubVillageRepository ssSubVillageRepository;
    private final SubVillageService subVillageService;
    private final ModelMapper modelMapper;
    private final UserServiceApiInterface userServiceApiInterface;
    private final UserRepository userRepository;

    /** Self reference so internal calls go through the Spring proxy and keep their {@code @Transactional} behaviour. */
    private ShasthyaShebikaServiceImpl self;

    /** Writes audit_log rows for the bulk updates below, which bypass the Hibernate listener (UHIS-1526). */
    private final BulkAuditLogger bulkAuditLogger;

    private static final String AUDIT_SS = "ShasthyaShebika";
    private static final String AUDIT_SS_SUB_VILLAGE = "SsSubVillage";
    private static final String AUDIT_IS_ACTIVE = "isActive";
    private static final String AUDIT_IS_DELETED = "isDeleted";

    public ShasthyaShebikaServiceImpl(ShasthyaShebikaRepository shasthyaShebikaRepository,
                                      SsSubVillageRepository ssSubVillageRepository,
                                      SubVillageService subVillageService,
                                      ModelMapper modelMapper,
                                      UserServiceApiInterface userServiceApiInterface,
                                      UserRepository userRepository,
                                      BulkAuditLogger bulkAuditLogger,
                                      @Lazy ShasthyaShebikaServiceImpl self) {
        this.shasthyaShebikaRepository = shasthyaShebikaRepository;
        this.ssSubVillageRepository = ssSubVillageRepository;
        this.subVillageService = subVillageService;
        this.modelMapper = modelMapper;
        this.userServiceApiInterface = userServiceApiInterface;
        this.userRepository = userRepository;
        this.bulkAuditLogger = bulkAuditLogger;
        this.self = self;
    }

    /**
     * Validates that a Shasthya Kormi user exists in the system.
     * This method verifies:
     * 1. The user exists in the user table
     * 2. The user has the SHASTIYA_KORMI role
     * 3. The user is active
     *
     * @param shasthyaKormiId The ID of the Shasthya Kormi user to validate.
     * @throws BadRequestException if the user ID is null or user doesn't have required role.
     * @throws DataNotFoundException if the user doesn't exist or is inactive.
     */
    private void validateShasthyaKormiUserExists(Long shasthyaKormiId) {
        if (shasthyaKormiId == null) {
            throw new BadRequestException(1011, "Shasthya Kormi ID cannot be null");
        }

        // Skip validation if userServiceApiInterface is not available (e.g., in some test scenarios)
        if (userServiceApiInterface == null) {
            return;
        }

        try {
            // Create search request with user ID
            // Call user service to get user details
            ResponseEntity<SuccessMessage<UserResponseDTO>> response = userServiceApiInterface
                    .getUserById(CommonUtil.getAuthToken(), CommonUtil.getClient(), shasthyaKormiId, false);

            if (response == null) {
                throw new DataNotFoundException(1010, "Shasthya Kormi user not found with ID: " + shasthyaKormiId);
            }
            SuccessMessage<UserResponseDTO> responseBody = response.getBody();
            if (responseBody == null || responseBody.getEntity() == null) {
                throw new DataNotFoundException(1010, "Shasthya Kormi user not found with ID: " + shasthyaKormiId);
            }

            UserResponseDTO user = modelMapper.map(responseBody.getEntity(), UserResponseDTO.class);
            validateActiveShasthyaKormi(user);

        } catch (DataNotFoundException | BadRequestException e) {
            // Re-throw our custom exceptions
            throw e;
        } catch (FeignException e) {
            // Handle Feign-specific exceptions
            if (e.status() == 404) {
                throw new DataNotFoundException(1010, "Shasthya Kormi user not found with ID: " + shasthyaKormiId);
            }
                throw new DataNotFoundException(1010, "Failed to validate Shasthya Kormi user: " + e.getMessage());
        }catch (Exception e) {
            // Wrap any other exception (like Feign exceptions) in DataNotFoundException
            throw new DataNotFoundException(1010, "Failed to validate Shasthya Kormi user: " + e.getMessage());
        }
    }

    /**
     * Validates that the given user is active and has the SHASTIYA_KORMI role.
     *
     * @param user The user details, either fetched from user-service or returned by its add/update user API.
     * @throws DataNotFoundException if the user is inactive.
     * @throws BadRequestException if the user doesn't have the SHASTIYA_KORMI role.
     */
    private void validateActiveShasthyaKormi(UserResponseDTO user) {
        if (!user.isActive()) {
            throw new DataNotFoundException(1010, "Shasthya Kormi user is not active");
        }
        boolean hasShasthyaKormiRole = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> SHASTIYA_KORMI.equals(role.getName()));
        if (!hasShasthyaKormiRole) {
            throw new BadRequestException(1011, "User does not have SHASTIYA_KORMI role");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    @Override
    public ShasthyaShebikaDTO createShasthyaShebika(ShasthyaShebikaAssignmentDTO assignmentDTO) {
        // 0. Validate input DTO
        validateAssignmentDTO(assignmentDTO);

        // 1. Validate SS ID format (SS01-SS50)
        validateSsId(assignmentDTO.getSsId());

        // 2. Validate SS ID is unique for this SK user
        if (!isSsIdAvailableForSk(assignmentDTO.getSsId(), assignmentDTO.getShasthyaKormiId())) {
            throw new DataConflictException(10220, assignmentDTO.getSsId());
        }

        // 3. Validate SK user exists
        // Note: Foreign key constraint at database level ensures referential integrity
        // Additional role validation (SHASTIYA_KORMI) should be handled at controller level
        validateShasthyaKormiUserExists(assignmentDTO.getShasthyaKormiId());

        // 4. Validate sub-villages exist and are available
        if (assignmentDTO.getSubVillageIds() != null && !assignmentDTO.getSubVillageIds().isEmpty()) {
            validateSubVillagesExist(assignmentDTO.getSubVillageIds());
            // A pre-closed historical row does not reserve the sub-village; it may
            // coexist with the current open assignment for migration purposes.
            if (assignmentDTO.getEffectiveTo() == null) {
                List<Long> unavailableSubVillages = getUnavailableSubVillageIds(assignmentDTO.getSubVillageIds());
                if (!unavailableSubVillages.isEmpty()) {
                    throw new DataConflictException(10221, unavailableSubVillages.toString());
                }
            }
        }

        // 5. Create SS entity
        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setName(assignmentDTO.getName());
        ss.setPhoneNumber(assignmentDTO.getPhoneNumber());
        ss.setSsId(assignmentDTO.getSsId());
        ss.setShasthyaKormiId(assignmentDTO.getShasthyaKormiId());
        ss.setActive(true);
        ss.setDeleted(false);

        // Set tenant and audit fields
        Long tenantId = UserSelectedTenantContextHolder.get();
        Long userId = getUserIdFromContext();
        ss.setTenantId(tenantId);
        ss.setCreatedBy(userId);
        ss.setUpdatedBy(userId);

        ss = shasthyaShebikaRepository.save(ss);

        // 6. Assign sub-villages if provided
        if (assignmentDTO.getSubVillageIds() != null && !assignmentDTO.getSubVillageIds().isEmpty()) {
            assignSubVillagesToSs(ss.getId(), assignmentDTO.getSubVillageIds(), assignmentDTO.getEffectiveFrom(), assignmentDTO.getEffectiveTo());
        }

        // 7. Return DTO with sub-villages
        return buildShasthyaShebikaDTO(ss, assignmentDTO.getSubVillageIds());
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    @Override
    public ShasthyaShebikaDTO updateShasthyaShebika(Long id, ShasthyaShebikaAssignmentDTO assignmentDTO) {
        // 0. Validate input
        validateAssignmentDTO(assignmentDTO);
        // 1. Find existing SS
        ShasthyaShebika existingSs = shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(id);
        if (existingSs == null) {
            throw new DataNotFoundException(1010);
        }

        // 2. Validate SK user if changed
        if (!existingSs.getShasthyaKormiId().equals(assignmentDTO.getShasthyaKormiId())) {
            validateShasthyaKormiUserExists(assignmentDTO.getShasthyaKormiId());
        }

        // 3. Validate SS ID format if changed
        if (!existingSs.getSsId().equals(assignmentDTO.getSsId()) 
                || !existingSs.getShasthyaKormiId().equals(assignmentDTO.getShasthyaKormiId())) {
            validateSsId(assignmentDTO.getSsId());
            // Check if new SS ID is available for this SK user
            if (!isSsIdAvailableForSk(assignmentDTO.getSsId(), assignmentDTO.getShasthyaKormiId())) {
                throw new DataConflictException(10220, assignmentDTO.getSsId());
            }
        }

        // 4. Validate sub-villages if provided
        validateSubVillagesForUpdate(id, assignmentDTO);

        // 5. Update SS entity
        existingSs.setName(assignmentDTO.getName());
        existingSs.setPhoneNumber(assignmentDTO.getPhoneNumber());
        existingSs.setSsId(assignmentDTO.getSsId());
        existingSs.setShasthyaKormiId(assignmentDTO.getShasthyaKormiId());
        if (assignmentDTO.getIsActive() != null) {
            existingSs.setActive(assignmentDTO.getIsActive());
        }
        existingSs.setUpdatedBy(getUserIdFromContext());

        existingSs = shasthyaShebikaRepository.save(existingSs);

        // 6. Update sub-village assignments
        if (assignmentDTO.getSubVillageIds() != null) {
            updateSubVillageAssignments(id, assignmentDTO.getSubVillageIds(), assignmentDTO.getEffectiveFrom(), assignmentDTO.getEffectiveTo());
        }

        // 7. Return updated DTO
        return buildShasthyaShebikaDTO(existingSs, assignmentDTO.getSubVillageIds());
    }

    /**
     * Validates the sub-villages of an update request: they must exist, and those newly assigned to the SS
     * must not already be held by another SS (unless the assignment is time-bound via {@code effectiveTo}).
     *
     * @param id            the SS being updated
     * @param assignmentDTO the update request
     */
    private void validateSubVillagesForUpdate(Long id, ShasthyaShebikaAssignmentDTO assignmentDTO) {
        if (assignmentDTO.getSubVillageIds() == null || assignmentDTO.getSubVillageIds().isEmpty()) {
            return;
        }
        validateSubVillagesExist(assignmentDTO.getSubVillageIds());

        // Get current non-deleted assignments (active + inactive) to align with reconciliation logic.
        List<Long> currentSubVillageIds = ssSubVillageRepository
                .findSubVillageIdsByShasthyaShebikaIdIncludingInactive(id);

        // Find sub-villages that are being newly assigned
        List<Long> newSubVillageIds = assignmentDTO.getSubVillageIds().stream()
                .filter(subVillageId -> !currentSubVillageIds.contains(subVillageId))
                .toList();

        // Check if new sub-villages are available
        if (!newSubVillageIds.isEmpty() && assignmentDTO.getEffectiveTo() == null) {
            List<Long> unavailableSubVillages = getUnavailableSubVillageIds(newSubVillageIds);
            if (!unavailableSubVillages.isEmpty()) {
                throw new DataConflictException(10221, unavailableSubVillages.toString());
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, List<ShasthyaShebikaDTO>> getByShasthyaKormiIdList(List<Long> shasthyaKormiIds) {
        return getByShasthyaKormiIdList(shasthyaKormiIds, false);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, List<ShasthyaShebikaDTO>> getByShasthyaKormiIdList(List<Long> shasthyaKormiIds,
            boolean includeDeleted) {
        if (shasthyaKormiIds == null || shasthyaKormiIds.isEmpty()) {
            return Collections.emptyMap();
        }

        // Fetch all SS for the given SK user IDs
        List<ShasthyaShebika> ssList = shasthyaShebikaRepository
                .findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds);

        // Initialize result map with empty lists for all requested SK user IDs
        Map<Long, List<ShasthyaShebikaDTO>> result = new HashMap<>();
        for (Long shasthyaKormiId : shasthyaKormiIds) {
            result.put(shasthyaKormiId, new ArrayList<>());
        }

        if (!ssList.isEmpty()) {
            // Batch fetch all non-deleted sub-village assignments for all SS (Fix N+1 query problem).
            // Inactive assignments are included so deactivated SS still display the
            // (inactive) assignments they held, with their assignment timestamps.
            List<Long> ssIds = ssList.stream()
                    .map(ShasthyaShebika::getId)
                    .toList();
            List<SsSubVillage> allAssignments = ssSubVillageRepository
                    .findByShasthyaShebikaIdInAndIsDeletedFalse(ssIds);

            // Group assignments by SS ID
            Map<Long, List<SsSubVillage>> ssToAssignmentsMap = allAssignments.stream()
                    .collect(Collectors.groupingBy(SsSubVillage::getShasthyaShebikaId));

            // Resolve each SS's relevant (post-filter) assignments up front so the union of
            // sub-village IDs across all SS can be batch-fetched once (fixes N+1 on
            // subVillageService.getSubVillageBasicsByIds, previously called once per SS below).
            Map<Long, List<SsSubVillage>> relevantAssignmentsBySsId = new HashMap<>();
            Set<Long> allSubVillageIds = new HashSet<>();
            for (ShasthyaShebika ss : ssList) {
                List<SsSubVillage> assignments = ssToAssignmentsMap.getOrDefault(ss.getId(),
                        Collections.emptyList());
                if (ss.isActive()) {
                    assignments = assignments.stream().filter(SsSubVillage::isActive).toList();
                }
                relevantAssignmentsBySsId.put(ss.getId(), assignments);
                assignments.forEach(assignment -> allSubVillageIds.add(assignment.getSubVillageId()));
            }
            Map<Long, SubVillageDTO> subVillageBasicsById = subVillageService
                    .getSubVillageBasicsByIds(new ArrayList<>(allSubVillageIds)).stream()
                    .collect(Collectors.toMap(SubVillageDTO::getId, dto -> dto, (first, second) -> first));

            // Build DTOs with sub-villages: active SS show their active assignments,
            // deactivated SS show all non-deleted assignments they held
            for (ShasthyaShebika ss : ssList) {
                List<SsSubVillage> assignments = relevantAssignmentsBySsId.getOrDefault(ss.getId(),
                        Collections.emptyList());
                List<Long> subVillageIds = assignments.stream().map(SsSubVillage::getSubVillageId).toList();
                ShasthyaShebikaDTO dto = buildShasthyaShebikaDTO(ss, subVillageIds, subVillageBasicsById);
                applyAssignedAt(dto, assignments);
                result.get(ss.getShasthyaKormiId()).add(dto);
            }
        }

        if (includeDeleted) {
            appendDeletedShasthyaShebikas(shasthyaKormiIds, result);
        }

        return result;
    }

    /**
     * Sets {@code assignedAt} on each sub-village of the DTO from the matching
     * assignment row's creation timestamp.
     *
     * @param dto         The SS DTO whose sub-villages should be enriched.
     * @param assignments The assignment rows backing the DTO's sub-villages.
     */
    private void applyAssignedAt(ShasthyaShebikaDTO dto, List<SsSubVillage> assignments) {
        if (dto.getSubVillages() == null || dto.getSubVillages().isEmpty()
                || assignments == null || assignments.isEmpty()) {
            return;
        }
        Map<Long, Date> assignedAtBySubVillageId = assignments.stream()
                .collect(Collectors.toMap(SsSubVillage::getSubVillageId, SsSubVillage::getCreatedAt,
                        (first, second) -> first));
        dto.getSubVillages().forEach(subVillage ->
                subVillage.setAssignedAt(assignedAtBySubVillageId.get(subVillage.getId())));
    }

    /**
     * Appends soft-deleted SS records (with the sub-village assignments they held at
     * deletion time) to the result map.
     * <p>
     * Soft-delete of an SS stamps the same {@code deletedAt} on the SS row and on every
     * assignment soft-deleted in that operation, so assignment history is reconstructed by
     * matching {@code updatedAt} to the SS deletion timestamp (not by a clock heuristic).
     * Rows soft-deleted earlier (e.g. villages removed through edits) carry a different
     * {@code updatedAt} and are excluded.
     * </p>
     *
     * @param shasthyaKormiIds The SK user IDs being queried.
     * @param result           The result map to append deleted SS DTOs to.
     */
    private void appendDeletedShasthyaShebikas(List<Long> shasthyaKormiIds,
            Map<Long, List<ShasthyaShebikaDTO>> result) {
        List<ShasthyaShebika> deletedSsList = shasthyaShebikaRepository
                .findByShasthyaKormiIdInAndIsDeletedTrue(shasthyaKormiIds);
        if (deletedSsList.isEmpty()) {
            return;
        }

        List<Long> deletedSsIds = deletedSsList.stream().map(ShasthyaShebika::getId).toList();
        Map<Long, List<SsSubVillage>> deletedAssignmentsBySsId = ssSubVillageRepository
                .findByShasthyaShebikaIdInAndIsDeletedTrue(deletedSsIds).stream()
                .collect(Collectors.groupingBy(SsSubVillage::getShasthyaShebikaId));

        // Batch resolve the names of the users who performed the deletions
        Set<Long> deletedByIds = deletedSsList.stream()
                .map(ShasthyaShebika::getUpdatedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> deletedByNames = deletedByIds.isEmpty() ? Collections.emptyMap()
                : userRepository.findAllById(deletedByIds).stream()
                        .collect(Collectors.toMap(User::getId, this::formatUserDisplayName));

        for (ShasthyaShebika ss : deletedSsList) {
            List<SsSubVillage> assignmentsAtDeletion = filterAssignmentsAtDeletion(
                    deletedAssignmentsBySsId.getOrDefault(ss.getId(), Collections.emptyList()), ss.getUpdatedAt());
            List<Long> subVillageIds = assignmentsAtDeletion.stream()
                    .map(SsSubVillage::getSubVillageId)
                    .toList();

            ShasthyaShebikaDTO dto = modelMapper.map(ss, ShasthyaShebikaDTO.class);
            dto.setIsActive(ss.isActive());
            if (!subVillageIds.isEmpty()) {
                // Bare basics only — nested DTOs must not show a later assignee as "current".
                dto.setSubVillages(subVillageService.getSubVillageBasicsByIds(subVillageIds));
                applyAssignedAt(dto, assignmentsAtDeletion);
            }
            dto.setIsDeleted(Boolean.TRUE);
            dto.setDeletedAt(ss.getUpdatedAt());
            dto.setDeletedByName(deletedByNames.get(ss.getUpdatedBy()));

            List<ShasthyaShebikaDTO> skResult = result.get(ss.getShasthyaKormiId());
            if (skResult != null) {
                skResult.add(dto);
            }
        }
    }

    /**
     * Filters soft-deleted assignment rows down to those stamped with the SS deletion time
     * (i.e. soft-deleted together with the SS via the shared {@code deletedAt}).
     *
     * @param deletedAssignments All soft-deleted assignment rows of the SS.
     * @param ssDeletedAt        The SS deletion timestamp.
     * @return Assignment rows soft-deleted at the same moment as the SS.
     */
    private List<SsSubVillage> filterAssignmentsAtDeletion(List<SsSubVillage> deletedAssignments,
            Date ssDeletedAt) {
        if (deletedAssignments.isEmpty() || ssDeletedAt == null) {
            return Collections.emptyList();
        }
        long deletionTime = ssDeletedAt.getTime();
        return deletedAssignments.stream()
                .filter(assignment -> assignment.getUpdatedAt() != null
                        && assignment.getUpdatedAt().getTime() == deletionTime)
                .toList();
    }

    /**
     * Builds a display name from a user's first and last name.
     *
     * @param user The user entity.
     * @return The display name, or {@code null} when both names are missing.
     */
    private String formatUserDisplayName(User user) {
        String displayName = Stream.of(user.getFirstName(), user.getLastName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(Constants.SPACE))
                .trim();
        return displayName.isEmpty() ? null : displayName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ShasthyaShebikaDTO> getByShasthyaKormiId(Long shasthyaKormiId) {
        if (shasthyaKormiId == null) {
            return Collections.emptyList();
        }
        // Reuse the existing batch method and extract the list for the single user
        Map<Long, List<ShasthyaShebikaDTO>> result = getByShasthyaKormiIdList(List.of(shasthyaKormiId));
        return result.getOrDefault(shasthyaKormiId, Collections.emptyList());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SubVillageDTO> getSubVillagesBySsId(Long ssId) {
        if (ssId == null) {
            return Collections.emptyList();
        }

        // Get sub-village IDs directly using projection query (performance optimization)
        List<Long> subVillageIds = ssSubVillageRepository
                .findSubVillageIdsByShasthyaShebikaId(ssId);

        if (subVillageIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Fetch sub-village details (basics only — do not overlay current assignment from another SS)
        return subVillageService.getSubVillageBasicsByIds(subVillageIds);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    @Override
    public void removeShasthyaShebika(List<Long> ssIds) {
        if (ssIds == null || ssIds.isEmpty()) {
            return;
        }

        Long userId = getUserIdFromContext();
        // Shared stamp so assignment history can be reconstructed by exact updatedAt match.
        Date deletedAt = new Date();

        // Snapshot old state first: the bulk updates below bypass the audit listener.
        Map<Long, Map<String, Object>> ssBefore = auditState(shasthyaShebikaRepository.findAuditStateByIds(ssIds));
        Map<Long, Map<String, Object>> assignmentsBefore =
                auditState(ssSubVillageRepository.findAuditStateByShasthyaShebikaIds(ssIds));

        // Bulk soft delete SS records using query-based update
        shasthyaShebikaRepository.softDeleteByIds(ssIds, userId, deletedAt);

        // Bulk soft delete SS-sub-village assignments using query-based update
        ssSubVillageRepository.softDeleteByShasthyaShebikaIds(ssIds, userId, deletedAt);

        Map<String, Object> removed = Map.of(AUDIT_IS_ACTIVE, false, AUDIT_IS_DELETED, true);
        bulkAuditLogger.recordUpdate(AUDIT_SS, ssBefore, removed, userId);
        bulkAuditLogger.recordUpdate(AUDIT_SS_SUB_VILLAGE, assignmentsBefore, removed, userId);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    @Override
    public void removeShasthyaShebikasByKormiId(Long shasthyaKormiId) {
        if (shasthyaKormiId == null) {
            return;
        }
        List<Long> ssIds = shasthyaShebikaRepository
                .findByShasthyaKormiIdInAndIsDeletedFalse(List.of(shasthyaKormiId))
                .stream().map(ShasthyaShebika::getId).toList();
        self.removeShasthyaShebika(ssIds);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    @Override
    public void activateOrDeactivateShasthyaShebika(List<Long> ids, boolean isActive) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> distinctIds = ids.stream().distinct().toList();
        List<ShasthyaShebika> found = shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(distinctIds);
        if (found.size() != distinctIds.size()) {
            throw new DataNotFoundException(1010, "One or more Shasthya Shebika not found");
        }
        Long tenantFilter = UserSelectedTenantContextHolder.get();
        if (tenantFilter != null) {
            for (ShasthyaShebika ss : found) {
                if (!tenantFilter.equals(ss.getTenantId())) {
                    throw new DataNotFoundException(1010, "One or more Shasthya Shebika not found");
                }
            }
        }
        Long userId = getUserIdFromContext();
        Map<Long, Map<String, Object>> ssBefore = auditState(shasthyaShebikaRepository.findAuditStateByIds(distinctIds));
        Map<Long, Map<String, Object>> assignmentsBefore =
                auditState(ssSubVillageRepository.findAuditStateByShasthyaShebikaIds(distinctIds));
        int ssUpdated = shasthyaShebikaRepository.activateOrDeactivateByIds(distinctIds, isActive, userId);
        if (ssUpdated != distinctIds.size()) {
            throw new DataNotFoundException(1010, "One or more Shasthya Shebika could not be updated");
        }
        // The bulk JPQL update bypasses the persistence context; keep the already-managed entities in step
        // so later reads in the same transaction (e.g. the Kormi-with-Shebikas response) see the new state.
        found.forEach(ss -> {
            ss.setActive(isActive);
            ss.setUpdatedBy(userId);
        });
        ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(distinctIds, isActive, userId);
        bulkAuditLogger.recordUpdate(AUDIT_SS, ssBefore, Map.of(AUDIT_IS_ACTIVE, isActive), userId);
        bulkAuditLogger.recordUpdate(AUDIT_SS_SUB_VILLAGE, assignmentsBefore,
                Map.of(AUDIT_IS_ACTIVE, isActive), userId);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    @Override
    public void clearSubVillageAssignmentsByTenantId(Long tenantId) {
        if (tenantId == null) {
            return;
        }
        Long userId = getUserIdFromContext();
        Map<Long, Map<String, Object>> before =
                auditState(ssSubVillageRepository.findAuditStateByHealthFacilityOrganizationId(tenantId));
        ssSubVillageRepository.softDeleteByHealthFacilityOrganizationId(tenantId, userId);
        bulkAuditLogger.recordUpdate(AUDIT_SS_SUB_VILLAGE, before,
                Map.of(AUDIT_IS_ACTIVE, false, AUDIT_IS_DELETED, true), userId);
    }


    @Transactional
    @Override
    public ShasthyaKormiWithShebikasResponseDTO createOrUpdateKormiWithShebikas(ShasthyaKormiWithShebikasRequestDTO request) {
        if (request == null || request.getShasthyaKormi() == null) {
            Logger.logError("createOrUpdateKormiWithShebikas: request or shasthyaKormi is null");
            throw new BadRequestException(1011, "Shasthya Kormi user details are required");
        }

        boolean isKormiUpdate = request.getShasthyaKormi().getId() != null;
        int shebikaCount = request.getShasthyaShebikas() != null ? request.getShasthyaShebikas().size() : 0;
        Logger.logInfo("createOrUpdateKormiWithShebikas: start, isKormiUpdate=" + isKormiUpdate
                + ", shebikaCount=" + shebikaCount + ", username=" + request.getShasthyaKormi().getUsername());

        UserResponseDTO kormiUser = createOrUpdateKormiUser(request, isKormiUpdate);
        if (kormiUser == null || kormiUser.getId() == null) {
            Logger.logError("createOrUpdateKormiWithShebikas: user service returned null or null id for username="
                    + request.getShasthyaKormi().getUsername());
            throw new DataNotFoundException(1010, "Failed to create or update Shasthya Kormi user");
        }

        Long kormiUserId = kormiUser.getId();
        Logger.logInfo("createOrUpdateKormiWithShebikas: Kormi user created/updated successfully, kormiUserId=" + kormiUserId);

        List<ShasthyaShebikaItemDTO> items = request.getShasthyaShebikas() != null
                ? request.getShasthyaShebikas()
                : Collections.emptyList();

        try {
            syncShebikasForKormi(kormiUser, items);
            List<ShasthyaShebikaDTO> shebikaDtos = getByShasthyaKormiId(kormiUserId);
            Logger.logInfo("createOrUpdateKormiWithShebikas: success, kormiUserId=" + kormiUserId
                    + ", shebikasReturned=" + shebikaDtos.size());
            // user-service is asked not to enrich Shebikas (avoids a callback into admin-service before the
            // sync above), so attach the post-sync list here.
            kormiUser.setShasthyaShebikas(shebikaDtos);
            return new ShasthyaKormiWithShebikasResponseDTO(kormiUser, shebikaDtos);
        } catch (Exception e) {
            Logger.logError("createOrUpdateKormiWithShebikas: Kormi user created/updated (kormiUserId=" + kormiUserId
                    + ") but shebika sync failed. Check logs above for item index and ssId. error=" + e.getMessage(), e);
            throw e;
        }
    }

    private UserResponseDTO createOrUpdateKormiUser(ShasthyaKormiWithShebikasRequestDTO request, boolean isKormiUpdate) {
        try {
            if (isKormiUpdate) {
                UserResponseDTO kormiUser = userServiceApiInterface.updateAdmin(
                        CommonUtil.getAuthToken(),
                        CommonUtil.getAuthCookie(),
                        UserContextHolder.getUserDto().getClient(),
                        false,
                        request.getShasthyaKormi()).getBody();
                Logger.logInfo("createOrUpdateKormiWithShebikas: Kormi user update API returned");
                return kormiUser;
            }
            UserResponseDTO kormiUser = userServiceApiInterface.addAdmin(
                    CommonUtil.getAuthToken(),
                    CommonUtil.getAuthCookie(),
                    UserContextHolder.getUserDto().getClient(),
                    false,
                    request.getShasthyaKormi()).getBody();
            Logger.logInfo("createOrUpdateKormiWithShebikas: Kormi user create API returned");
            return kormiUser;
        } catch (Exception e) {
            Logger.logError("createOrUpdateKormiWithShebikas: failed to create/update Kormi user, username="
                    + request.getShasthyaKormi().getUsername() + ", error=" + e.getMessage(), e);
            throw e;
        }
    }

    private void syncShebikasForKormi(UserResponseDTO kormiUser, List<ShasthyaShebikaItemDTO> items) {
        Long kormiUserId = kormiUser.getId();
        Set<Long> payloadIds = collectPayloadShebikaIds(items);
        List<ShasthyaShebika> currentList = shasthyaShebikaRepository
                .findByShasthyaKormiIdInAndIsDeletedFalse(List.of(kormiUserId));
        deactivateAndRemoveOrphanShebikas(currentList, payloadIds);

        List<ShasthyaShebikaAssignmentDTO> toCreate = new ArrayList<>();
        List<ShasthyaShebikaItemDTO> toUpdate = new ArrayList<>();
        for (ShasthyaShebikaItemDTO item : items) {
            if (item.getId() == null) {
                toCreate.add(toAssignmentDTO(item, kormiUserId));
            } else {
                toUpdate.add(item);
            }
        }
        applyBulkShebikaSync(toCreate, toUpdate, kormiUser);
    }

    private Set<Long> collectPayloadShebikaIds(List<ShasthyaShebikaItemDTO> items) {
        Set<Long> payloadIds = new HashSet<>();
        for (ShasthyaShebikaItemDTO item : items) {
            if (item.getId() != null) {
                payloadIds.add(item.getId());
            }
        }
        return payloadIds;
    }

    private void deactivateAndRemoveOrphanShebikas(List<ShasthyaShebika> currentList, Set<Long> payloadIds) {
        // Both lists are taken from the state before any change: deactivation updates these managed
        // entities in place, so computing toSoftDelete afterwards would also soft-delete the just-deactivated ones.
        List<Long> toDeactivate = currentList.stream()
                .filter(ShasthyaShebika::isActive)
                .map(ShasthyaShebika::getId)
                .filter(id -> !payloadIds.contains(id))
                .toList();
        List<Long> toSoftDelete = currentList.stream()
                .filter(ss -> !ss.isActive())
                .map(ShasthyaShebika::getId)
                .filter(id -> !payloadIds.contains(id))
                .toList();

        if (!toDeactivate.isEmpty()) {
            Logger.logInfo("createOrUpdateKormiWithShebikas: deactivating " + toDeactivate.size()
                    + " active shebikas not in payload, ids=" + toDeactivate);
            self.activateOrDeactivateShasthyaShebika(toDeactivate, false);
        }
        if (!toSoftDelete.isEmpty()) {
            Logger.logInfo("createOrUpdateKormiWithShebikas: soft-deleting " + toSoftDelete.size()
                    + " inactive shebikas not in payload, ids=" + toSoftDelete);
            self.removeShasthyaShebika(toSoftDelete);
        }
    }

    private void applyBulkShebikaSync(List<ShasthyaShebikaAssignmentDTO> toCreate,
                                      List<ShasthyaShebikaItemDTO> toUpdate,
                                      UserResponseDTO kormiUser) {
        Long kormiUserId = kormiUser.getId();
        Logger.logInfo("createOrUpdateKormiWithShebikas: bulk create count=" + toCreate.size()
                + ", bulk update count=" + toUpdate.size());
        try {
            if (!toUpdate.isEmpty()) {
                toUpdate.sort(Comparator.comparing(item -> Boolean.FALSE.equals(item.getIsActive()) ? 0 : 1));
                self.updateShasthyaShebikasBulk(toUpdate, kormiUserId);
                Logger.logInfo("createOrUpdateKormiWithShebikas: bulk updated " + toUpdate.size() + " SS");
            }
            if (!toCreate.isEmpty()) {
                Set<Long> deactivatedEntityIds = toUpdate.stream()
                        .filter(i -> Boolean.FALSE.equals(i.getIsActive()))
                        .map(ShasthyaShebikaItemDTO::getId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toCollection(HashSet::new));
                self.createShasthyaShebikasBulk(toCreate, deactivatedEntityIds, kormiUser);
                Logger.logInfo("createOrUpdateKormiWithShebikas: bulk created " + toCreate.size() + " SS");
            }
        } catch (Exception e) {
            Logger.logError("createOrUpdateKormiWithShebikas: Kormi user already created (kormiUserId=" + kormiUserId
                    + ") but SS bulk sync failed. error=" + e.getMessage(), e);
            throw e;
        }
    }

    private ShasthyaShebikaAssignmentDTO toAssignmentDTO(ShasthyaShebikaItemDTO item, Long shasthyaKormiId) {
        ShasthyaShebikaAssignmentDTO dto = new ShasthyaShebikaAssignmentDTO();
        dto.setName(item.getName());
        dto.setSsId(item.getSsId());
        dto.setPhoneNumber(item.getPhoneNumber());
        dto.setSubVillageIds(item.getSubVillageIds());
        dto.setShasthyaKormiId(shasthyaKormiId);
        dto.setIsActive(item.getIsActive());
        dto.setEffectiveFrom(item.getEffectiveFrom());
        dto.setEffectiveTo(item.getEffectiveTo());
        return dto;
    }

    /**
     * Creates multiple Shasthya Shebikas in one bulk save, then assigns sub-villages per SS.
     * Validates all assignments (SS ID format, uniqueness, sub-villages) before saving.
     * The Kormi is validated against {@code kormiUser} (the user-service add/update response) rather than
     * re-fetched from user-service.
     */
    @Transactional
    protected void createShasthyaShebikasBulk(List<ShasthyaShebikaAssignmentDTO> assignments,
            Set<Long> ignoreEntityIdsForSsIdCheck, UserResponseDTO kormiUser) {
        if (assignments == null || assignments.isEmpty()) {
            return;
        }
        Set<Long> ignoreIds = ignoreEntityIdsForSsIdCheck != null ? ignoreEntityIdsForSsIdCheck : Collections.emptySet();
        validateBulkCreateAssignments(assignments, ignoreIds, kormiUser);
        validateBulkSubVillageUniqueness(assignments);

        Long tenantId = UserSelectedTenantContextHolder.get();
        Long userId = getUserIdFromContext();
        List<ShasthyaShebika> entities = buildShebikaEntitiesForBulkCreate(assignments, tenantId, userId);
        shasthyaShebikaRepository.saveAll(entities);
        assignSubVillagesForBulkCreate(entities, assignments);
    }

    private void validateBulkCreateAssignments(List<ShasthyaShebikaAssignmentDTO> assignments, Set<Long> ignoreIds,
            UserResponseDTO kormiUser) {
        Long kormiUserId = assignments.get(0).getShasthyaKormiId();
        for (ShasthyaShebikaAssignmentDTO dto : assignments) {
            validateAssignmentDTO(dto);
            validateSsId(dto.getSsId());
        }
        validateActiveShasthyaKormi(kormiUser);

        List<String> ssIds = assignments.stream().map(ShasthyaShebikaAssignmentDTO::getSsId).toList();
        if (new HashSet<>(ssIds).size() != ssIds.size()) {
            throw new DataConflictException(10222, "");
        }
        for (String ssId : ssIds) {
            if (!isSsIdAvailableForSkIgnoringEntities(ssId, kormiUserId, ignoreIds)) {
                throw new DataConflictException(10220, ssId);
            }
        }
    }

    private void validateBulkSubVillageUniqueness(List<ShasthyaShebikaAssignmentDTO> assignments) {
        List<Long> allSubVillageIds = assignments.stream()
                .flatMap(dto -> dto.getSubVillageIds() != null ? dto.getSubVillageIds().stream() : Stream.empty())
                .toList();
        if (allSubVillageIds.size() != new HashSet<>(allSubVillageIds).size()) {
            throw new DataConflictException(10223, "");
        }
        if (!allSubVillageIds.isEmpty()) {
            validateSubVillagesExist(allSubVillageIds);
            List<Long> unavailable = getUnavailableSubVillageIds(allSubVillageIds);
            if (!unavailable.isEmpty()) {
                throw new DataConflictException(10221, unavailable.toString());
            }
        }
    }

    private List<ShasthyaShebika> buildShebikaEntitiesForBulkCreate(List<ShasthyaShebikaAssignmentDTO> assignments,
            Long tenantId, Long userId) {
        List<ShasthyaShebika> entities = new ArrayList<>();
        for (ShasthyaShebikaAssignmentDTO dto : assignments) {
            ShasthyaShebika ss = new ShasthyaShebika();
            ss.setName(dto.getName());
            ss.setPhoneNumber(dto.getPhoneNumber());
            ss.setSsId(dto.getSsId());
            ss.setShasthyaKormiId(dto.getShasthyaKormiId());
            ss.setActive(!Boolean.FALSE.equals(dto.getIsActive()));
            ss.setDeleted(false);
            ss.setTenantId(tenantId);
            ss.setCreatedBy(userId);
            ss.setUpdatedBy(userId);
            entities.add(ss);
        }
        return entities;
    }

    private void assignSubVillagesForBulkCreate(List<ShasthyaShebika> entities,
            List<ShasthyaShebikaAssignmentDTO> assignments) {
        for (int i = 0; i < entities.size(); i++) {
            List<Long> subVillageIds = assignments.get(i).getSubVillageIds();
            if (subVillageIds != null && !subVillageIds.isEmpty()) {
                ShasthyaShebikaAssignmentDTO dto = assignments.get(i);
                assignSubVillagesToSs(entities.get(i).getId(), subVillageIds, dto.getEffectiveFrom(), dto.getEffectiveTo());
            }
        }
    }

    /**
     * Updates multiple Shasthya Shebikas in one bulk load and one bulk save, then updates sub-village assignments per SS.
     */
    @Transactional
    protected void updateShasthyaShebikasBulk(List<ShasthyaShebikaItemDTO> updateItems, Long kormiUserId) {
        if (updateItems == null || updateItems.isEmpty()) {
            return;
        }
        validateBulkUpdateItems(updateItems);
        List<Long> ids = updateItems.stream()
                .map(ShasthyaShebikaItemDTO::getId)
                .filter(Objects::nonNull)
                .toList();

        List<ShasthyaShebika> existingList = shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(ids);
        if (existingList.size() != ids.size()) {
            throw new DataNotFoundException(1010, "One or more SS not found for update");
        }
        Map<Long, ShasthyaShebika> idToEntity = existingList.stream()
                .collect(Collectors.toMap(ShasthyaShebika::getId, ss -> ss));
        Map<Long, Boolean> oldActive = existingList.stream()
                .collect(Collectors.toMap(ShasthyaShebika::getId, ShasthyaShebika::isActive));

        applyShebikaFieldUpdates(updateItems, idToEntity, kormiUserId);
        shasthyaShebikaRepository.saveAll(existingList);

        syncActivationStateForBulkUpdate(updateItems, oldActive);
        syncSubVillageAssignmentsForBulkUpdate(updateItems, oldActive);
        shasthyaShebikaRepository.flush();
    }

    private void validateBulkUpdateItems(List<ShasthyaShebikaItemDTO> updateItems) {
        List<Long> ids = updateItems.stream()
                .map(ShasthyaShebikaItemDTO::getId)
                .filter(Objects::nonNull)
                .toList();
        if (ids.size() != updateItems.size()) {
            throw new BadRequestException(1011, "All update items must have id");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BadRequestException(1011, "Duplicate SS id in update list");
        }
    }

    private void applyShebikaFieldUpdates(List<ShasthyaShebikaItemDTO> updateItems,
            Map<Long, ShasthyaShebika> idToEntity, Long kormiUserId) {
        Long userId = getUserIdFromContext();
        for (ShasthyaShebikaItemDTO item : updateItems) {
            ShasthyaShebika existing = idToEntity.get(item.getId());
            if (existing == null) {
                continue;
            }
            ShasthyaShebikaAssignmentDTO dto = toAssignmentDTO(item, kormiUserId);
            validateAssignmentDTO(dto);

            boolean newActive = item.getIsActive() != null ? item.getIsActive() : existing.isActive();
            if (!existing.getSsId().equals(item.getSsId()) || !existing.getShasthyaKormiId().equals(kormiUserId)) {
                validateSsId(item.getSsId());
                if (!isSsIdAvailableForSkIgnoringEntities(item.getSsId(), kormiUserId, Set.of(item.getId()))) {
                    throw new DataConflictException(10220, item.getSsId());
                }
            }
            if (newActive && item.getSubVillageIds() != null && !item.getSubVillageIds().isEmpty()) {
                validateSubVillagesForBulkUpdate(item);
            }
            existing.setName(item.getName());
            existing.setPhoneNumber(item.getPhoneNumber());
            existing.setSsId(item.getSsId());
            existing.setShasthyaKormiId(kormiUserId);
            existing.setActive(newActive);
            existing.setUpdatedBy(userId);
        }
    }

    private void validateSubVillagesForBulkUpdate(ShasthyaShebikaItemDTO item) {
        validateSubVillagesExist(item.getSubVillageIds());
        List<Long> newSubVillageIds = item.getSubVillageIds().stream()
                .filter(svid -> !getSubVillageIdsForSs(item.getId()).contains(svid))
                .toList();
        if (!newSubVillageIds.isEmpty()) {
            List<Long> unavailable = getUnavailableSubVillageIds(newSubVillageIds);
            if (!unavailable.isEmpty()) {
                throw new DataConflictException(10221, unavailable.toString());
            }
        }
    }

    private void syncActivationStateForBulkUpdate(List<ShasthyaShebikaItemDTO> updateItems,
            Map<Long, Boolean> oldActive) {
        List<Long> idsToDeactivate = new ArrayList<>();
        List<Long> idsToActivate = new ArrayList<>();
        for (ShasthyaShebikaItemDTO item : updateItems) {
            boolean oldA = Boolean.TRUE.equals(oldActive.get(item.getId()));
            boolean newA = item.getIsActive() != null ? item.getIsActive() : oldA;
            if (oldA != newA) {
                if (newA) {
                    idsToActivate.add(item.getId());
                } else {
                    idsToDeactivate.add(item.getId());
                }
            }
        }
        Long userIdForActivation = getUserIdFromContext();
        if (!idsToDeactivate.isEmpty()) {
            self.activateOrDeactivateShasthyaShebika(idsToDeactivate, false);
        }
        applyShallowAndFullActivation(updateItems, idsToActivate, userIdForActivation);
    }

    private void applyShallowAndFullActivation(List<ShasthyaShebikaItemDTO> updateItems,
            List<Long> idsToActivate, Long userIdForActivation) {
        if (idsToActivate.isEmpty()) {
            return;
        }
        List<Long> shallowActivateIds = idsToActivate.stream()
                .filter(id -> updateItems.stream()
                        .anyMatch(i -> Objects.equals(i.getId(), id)
                                && Boolean.TRUE.equals(i.getIsActive())
                                && i.getSubVillageIds() != null))
                .toList();
        List<Long> fullActivateIds = idsToActivate.stream()
                .filter(id -> !shallowActivateIds.contains(id))
                .toList();

        if (!fullActivateIds.isEmpty()) {
            self.activateOrDeactivateShasthyaShebika(fullActivateIds, true);
        }
        if (!shallowActivateIds.isEmpty()) {
            Map<Long, Map<String, Object>> ssBefore =
                    auditState(shasthyaShebikaRepository.findAuditStateByIds(shallowActivateIds));
            Map<Long, Map<String, Object>> assignmentsBefore =
                    auditState(ssSubVillageRepository.findAuditStateByShasthyaShebikaIds(shallowActivateIds));
            shasthyaShebikaRepository.activateOrDeactivateByIds(shallowActivateIds, true, userIdForActivation);
            ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(shallowActivateIds, false, userIdForActivation);
            bulkAuditLogger.recordUpdate(AUDIT_SS, ssBefore, Map.of(AUDIT_IS_ACTIVE, true), userIdForActivation);
            bulkAuditLogger.recordUpdate(AUDIT_SS_SUB_VILLAGE, assignmentsBefore,
                    Map.of(AUDIT_IS_ACTIVE, false), userIdForActivation);
        }
    }

    private void syncSubVillageAssignmentsForBulkUpdate(List<ShasthyaShebikaItemDTO> updateItems,
            Map<Long, Boolean> oldActive) {
        for (ShasthyaShebikaItemDTO item : updateItems) {
            boolean newA = item.getIsActive() != null ? item.getIsActive() : Boolean.TRUE.equals(oldActive.get(item.getId()));
            if (newA && item.getSubVillageIds() != null) {
                updateSubVillageAssignments(item.getId(), item.getSubVillageIds(), item.getEffectiveFrom(), item.getEffectiveTo());
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isSsIdAvailableForSk(String ssId, Long shasthyaKormiId) {
        return isSsIdAvailableForSkIgnoringEntities(ssId, shasthyaKormiId, Collections.emptySet());
    }

    /**
     * Same as {@link #isSsIdAvailableForSk(String, Long)} but ignores SS entity rows (e.g. being deactivated in the same
     * request, or the row being updated) so availability checks do not false-positive before flush.
     */
    private boolean isSsIdAvailableForSkIgnoringEntities(String ssId, Long shasthyaKormiId, Set<Long> ignoreEntityIds) {
        if (ssId == null || shasthyaKormiId == null) {
            return false;
        }
        if (ignoreEntityIds == null || ignoreEntityIds.isEmpty()) {
            return shasthyaShebikaRepository
                    .findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse(ssId, shasthyaKormiId)
                    .isEmpty();
        }
        List<ShasthyaShebika> conflicts = shasthyaShebikaRepository.findActiveBySsIdAndKormiExcludingIds(ssId,
                shasthyaKormiId, new ArrayList<>(ignoreEntityIds));
        return conflicts.isEmpty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Long> getUnavailableSubVillageIds(List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Query for active assignments of these sub-villages
        List<SsSubVillage> existingAssignments = ssSubVillageRepository
            .findBySubVillageIdInAndEffectiveToIsNull(subVillageIds);

        return existingAssignments.stream()
                .map(SsSubVillage::getSubVillageId)
                .distinct()
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isSubVillageAvailable(Long subVillageId) {
        if (subVillageId == null) {
            return false;
        }

        // Check if there's an active assignment for this sub-village
        Optional<SsSubVillage> existing = ssSubVillageRepository
            .findBySubVillageIdAndEffectiveToIsNull(subVillageId);

        return existing.isEmpty();
    }

    // ========== Private Helper Methods ==========

    /**
     * Validates SS ID format (SS01-SS50).
     *
     * @param ssId The SS ID to validate.
     * @throws BadRequestException if SS ID format is invalid.
     */
    private void validateSsId(String ssId) {
        if (ssId == null || ssId.isEmpty()) {
            throw new BadRequestException(1011);
        }

        if (!SS_ID_PATTERN.matcher(ssId).matches()) {
            throw new BadRequestException(1011, "SS ID must be in format SS01-SS50");
        }
    }

    /**
     * Validates that all sub-villages exist and are active.
     * Uses batch fetch to avoid N+1 query problem.
     *
     * @param subVillageIds List of sub-village IDs to validate.
     * @throws DataNotFoundException if any sub-village doesn't exist or is inactive.
     */
    private void validateSubVillagesExist(List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return;
        }

        // Batch fetch sub-village basics (existence only; assignment enrichment is unnecessary here)
        List<SubVillageDTO> subVillages = subVillageService.getSubVillageBasicsByIds(subVillageIds);
        
        if (subVillages == null || subVillages.size() != subVillageIds.size()) {
            // Find which IDs are missing
            Set<Long> foundIds = subVillages == null ? Collections.emptySet() 
                    : subVillages.stream()
                        .map(SubVillageDTO::getId)
                        .collect(Collectors.toSet());

            List<Long> missingIds = subVillageIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .toList();
            
            throw new DataNotFoundException(1010, "Sub-villages not found: " + missingIds);
        }
    }

    /**
     * Assigns sub-villages to an SS.
     *
     * @param ssId          The SS ID.
     * @param subVillageIds List of sub-village IDs to assign.
     */
    private void assignSubVillagesToSs(Long ssId, List<Long> subVillageIds, Date requestedFrom,
            Date requestedTo) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return;
        }

        List<SsSubVillage> assignments = new ArrayList<>();
        Long userId = getUserIdFromContext();
        Long tenantId = UserSelectedTenantContextHolder.get();
        Date effectiveFrom = requestedFrom != null ? requestedFrom : new Date();

        for (Long subVillageId : subVillageIds) {
            // Double-check availability before assignment (defense in depth)
            if (requestedTo == null && !isSubVillageAvailable(subVillageId)) {
                throw new DataConflictException(10224, String.valueOf(subVillageId));
            }

            SsSubVillage assignment = new SsSubVillage();
            assignment.setShasthyaShebikaId(ssId);
            assignment.setSubVillageId(subVillageId);
            assignment.setActive(true);
            assignment.setDeleted(false);
            assignment.setTenantId(tenantId);
            assignment.setCreatedBy(userId);
            assignment.setUpdatedBy(userId);
            assignment.setEffectiveFrom(effectiveFrom);
            assignment.setEffectiveTo(requestedTo);
            assignment.setDeletedAt(requestedTo);
            if (requestedTo != null) {
                assignment.setActive(false);
                assignment.setDeleted(true);
            }
            assignments.add(assignment);
        }

        ssSubVillageRepository.saveAll(assignments);
    }

    /**
     * Reconciles sub-village assignments for an SS against the requested list.
     * <ul>
     *   <li>Requested villages with an existing non-deleted row are kept active
     *   (or reactivated if currently inactive).</li>
     *   <li>Existing non-deleted rows missing from the request are soft-deleted
     *   ({@code isActive=false, isDeleted=true}).</li>
     *   <li>Requested villages with no existing non-deleted row are inserted as
     *   new assignments.</li>
     * </ul>
     *
     * @param ssId          The SS ID.
     * @param subVillageIds Ordered list of desired sub-village IDs from the request payload.
     */
    private void updateSubVillageAssignments(Long ssId, List<Long> subVillageIds, Date requestedFrom,
            Date requestedTo) {
        Set<Long> requestedSubVillageIds = new HashSet<>(subVillageIds);
        List<SsSubVillage> existingAssignments = ssSubVillageRepository
                .findByShasthyaShebikaIdAndIsDeletedFalse(ssId);
        Long userId = getUserIdFromContext();

        // Reactivate assignments still in the request; soft-delete those removed from the payload.
        List<SsSubVillage> assignmentsToUpdate = new ArrayList<>();
        Set<Long> reconciledSubVillageIds = new HashSet<>();
        for (SsSubVillage assignment : existingAssignments) {
            Long subVillageId = assignment.getSubVillageId();
            boolean requested = requestedSubVillageIds.contains(subVillageId);
            if (requested) {
                reconciledSubVillageIds.add(subVillageId);
            }
            if (reconcileAssignment(assignment, requested, requestedFrom, requestedTo, userId)) {
                assignmentsToUpdate.add(assignment);
            }
        }

        if (!assignmentsToUpdate.isEmpty()) {
            ssSubVillageRepository.saveAll(assignmentsToUpdate);
        }

        List<Long> toAdd = subVillageIds.stream()
                .filter(id -> !reconciledSubVillageIds.contains(id))
                .toList();
        if (!toAdd.isEmpty()) {
            assignSubVillagesToSs(ssId, toAdd, requestedFrom, requestedTo);
        }
    }

    /**
     * Brings one existing assignment in line with the request: a requested but inactive row is reactivated,
     * a row missing from the request is soft-deleted, and a requested active row is left untouched.
     *
     * @return true when the assignment was modified and must be saved
     */
    private boolean reconcileAssignment(SsSubVillage assignment, boolean requested, Date requestedFrom,
            Date requestedTo, Long userId) {
        if (requested) {
            if (assignment.isActive()) {
                return false;
            }
            assignment.setActive(true);
            assignment.setDeleted(false);
            assignment.setDeletedAt(null);
            assignment.setEffectiveFrom(requestedFrom != null ? requestedFrom : new Date());
            assignment.setEffectiveTo(null);
        } else {
            assignment.setActive(false);
            assignment.setDeleted(true);
            Date closedAt = requestedTo != null ? requestedTo : new Date();
            assignment.setDeletedAt(closedAt);
            assignment.setEffectiveTo(closedAt);
        }
        assignment.setUpdatedBy(userId);
        return true;
    }

    /**
     * Gets sub-village IDs assigned to an SS.
     * <p>
     * Uses projection query for better performance (only retrieves IDs, not full
     * entities).
     * </p>
     *
     * @param ssId The SS ID.
     * @return List of sub-village IDs.
     */
    private List<Long> getSubVillageIdsForSs(Long ssId) {
        return ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaId(ssId);
    }

    /**
     * Builds a ShasthyaShebikaDTO from entity with sub-villages.
     *
     * @param ss            The ShasthyaShebika entity.
     * @param subVillageIds List of sub-village IDs (optional, if null will be
     *                      fetched).
     * @return ShasthyaShebikaDTO with sub-villages populated.
     */
    private ShasthyaShebikaDTO buildShasthyaShebikaDTO(ShasthyaShebika ss, List<Long> subVillageIds) {
        ShasthyaShebikaDTO dto = modelMapper.map(ss, ShasthyaShebikaDTO.class);
        // Ensure the DTO includes the correct activation flag even if ModelMapper naming differs.
        dto.setIsActive(ss.isActive());

        // Fetch sub-village basics only so nested DTOs do not show a different current assignee
        // when a village was later reassigned (View SK / deactivated / deleted context).
        if (subVillageIds != null && !subVillageIds.isEmpty()) {
            dto.setSubVillages(subVillageService.getSubVillageBasicsByIds(subVillageIds));
        } else {
            List<Long> ids = ss.isActive()
                    ? getSubVillageIdsForSs(ss.getId())
                    : ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(ss.getId());
            if (!ids.isEmpty()) {
                dto.setSubVillages(subVillageService.getSubVillageBasicsByIds(ids));
            }
        }

        // Note: shasthyaKormiName will be populated at controller level via
        // UserServiceApiInterface
        // if needed for display purposes

        return dto;
    }

    /**
     * Same as {@link #buildShasthyaShebikaDTO(ShasthyaShebika, List)} but resolves sub-village
     * basics from a pre-fetched, batch-loaded map instead of issuing one
     * {@code subVillageService.getSubVillageBasicsByIds} call per SS. Used by
     * {@link #getByShasthyaKormiIdList(List, boolean)} to fix the N+1 there.
     * <p>
     * Each SS gets its own copy of the shared template DTO (rather than the same instance)
     * so that per-SS mutation (e.g. {@link #applyAssignedAt}) doesn't leak across SS whose
     * assignments happen to reference the same sub-village.
     * </p>
     *
     * @param ss                    The ShasthyaShebika entity.
     * @param subVillageIds         This SS's sub-village IDs (never null; empty means none).
     * @param subVillageBasicsById  Pre-fetched sub-village basics, keyed by sub-village ID.
     * @return ShasthyaShebikaDTO with sub-villages populated.
     */
    private ShasthyaShebikaDTO buildShasthyaShebikaDTO(ShasthyaShebika ss, List<Long> subVillageIds,
            Map<Long, SubVillageDTO> subVillageBasicsById) {
        ShasthyaShebikaDTO dto = modelMapper.map(ss, ShasthyaShebikaDTO.class);
        dto.setIsActive(ss.isActive());
        if (subVillageIds != null && !subVillageIds.isEmpty()) {
            List<SubVillageDTO> subVillages = subVillageIds.stream()
                    .map(subVillageBasicsById::get)
                    .filter(Objects::nonNull)
                    .map(this::copySubVillageDTO)
                    .toList();
            dto.setSubVillages(subVillages);
        }
        return dto;
    }

    /**
     * Shallow-copies a {@link SubVillageDTO} so a shared, batch-fetched template can be safely
     * mutated per-SS (e.g. by {@link #applyAssignedAt}) without leaking between SS.
     */
    private SubVillageDTO copySubVillageDTO(SubVillageDTO source) {
        SubVillageDTO copy = new SubVillageDTO();
        BeanUtils.copyProperties(source, copy);
        return copy;
    }

    /**
     * Gets the user ID from UserContextHolder with null safety check.
     *
     * @return The user ID from context.
     * @throws BadRequestException if user context is not available.
     */
    /**
     * Converts an audit snapshot (id, isActive, isDeleted) into id -> old field values.
     */
    private static Map<Long, Map<String, Object>> auditState(List<Object[]> rows) {
        Map<Long, Map<String, Object>> state = new java.util.LinkedHashMap<>();
        for (Object[] row : rows) {
            Map<String, Object> fields = new java.util.LinkedHashMap<>();
            fields.put(AUDIT_IS_ACTIVE, row[1]);
            fields.put(AUDIT_IS_DELETED, row[2]);
            state.put(((Number) row[0]).longValue(), fields);
        }
        return state;
    }

    private Long getUserIdFromContext() {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        if (userDto == null || userDto.getId() == null) {
            throw new BadRequestException(1001, "User context not available");
        }
        return userDto.getId();
    }

    /**
     * Validates the assignment DTO for required fields.
     *
     * @param assignmentDTO The DTO to validate.
     * @throws BadRequestException if validation fails.
     */
    private void validateAssignmentDTO(ShasthyaShebikaAssignmentDTO assignmentDTO) {
        if (assignmentDTO == null) {
            throw new BadRequestException(1011, "Assignment DTO cannot be null");
        }
        if (assignmentDTO.getName() == null || assignmentDTO.getName().trim().isEmpty()) {
            throw new BadRequestException(1011, "SS name is required");
        }
        if (assignmentDTO.getSsId() == null || assignmentDTO.getSsId().trim().isEmpty()) {
            throw new BadRequestException(1011, "SS ID is required");
        }
        if (assignmentDTO.getShasthyaKormiId() == null) {
            throw new BadRequestException(1011, "Shasthya Kormi ID is required");
        }
        if (assignmentDTO.getEffectiveFrom() != null && assignmentDTO.getEffectiveTo() != null
                && assignmentDTO.getEffectiveTo().before(assignmentDTO.getEffectiveFrom())) {
            throw new BadRequestException(10225);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, String> getNamesByIds(List<Long> ids) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        shasthyaShebikaRepository.findAllById(ids.stream().filter(Objects::nonNull).distinct().toList())
                .forEach(ss -> names.put(ss.getId(), ss.getName()));
        return names;
    }
}

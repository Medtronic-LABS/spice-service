package com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.repository.ShasthyaShebikaRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SsSubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SsSubVillage;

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

    private static final Pattern SS_ID_PATTERN = Pattern.compile("^SS(0[1-9]|[1-4][0-9]|50)$");

    private final ShasthyaShebikaRepository shasthyaShebikaRepository;
    private final SsSubVillageRepository ssSubVillageRepository;
    private final SubVillageService subVillageService;
    private final ModelMapper modelMapper;

    public ShasthyaShebikaServiceImpl(ShasthyaShebikaRepository shasthyaShebikaRepository,
                                      SsSubVillageRepository ssSubVillageRepository,
                                      SubVillageService subVillageService,
                                      ModelMapper modelMapper) {
        this.shasthyaShebikaRepository = shasthyaShebikaRepository;
        this.ssSubVillageRepository = ssSubVillageRepository;
        this.subVillageService = subVillageService;
        this.modelMapper = modelMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ShasthyaShebikaDTO createShasthyaShebika(ShasthyaShebikaAssignmentDTO assignmentDTO) {
        // 1. Validate SS ID format (SS01-SS50)
        validateSsId(assignmentDTO.getSsId());

        // 2. Validate SS ID is unique for this SK user
        if (!isSsIdAvailableForSk(assignmentDTO.getSsId(), assignmentDTO.getShasthyaKormiId())) {
            throw new DataConflictException(1016, "SS ID already assigned to this SK user");
        }

        // 3. Validate SK user exists and has SHASTIYA_KORMI role
        // Note: User validation will be handled at controller level via UserServiceApiInterface
        // For now, we assume the user is validated before reaching this service

        // 4. Validate sub-villages exist and are available
        if (assignmentDTO.getSubVillageIds() != null && !assignmentDTO.getSubVillageIds().isEmpty()) {
            validateSubVillagesExist(assignmentDTO.getSubVillageIds());
            List<Long> unavailableSubVillages = getUnavailableSubVillageIds(assignmentDTO.getSubVillageIds());
            if (!unavailableSubVillages.isEmpty()) {
                throw new DataConflictException(1016, "Sub-villages already assigned: " + unavailableSubVillages);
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
        Long userId = UserContextHolder.getUserDto().getId();
        ss.setTenantId(tenantId);
        ss.setCreatedBy(userId);
        ss.setUpdatedBy(userId);

        ss = shasthyaShebikaRepository.save(ss);

        // 6. Assign sub-villages if provided
        if (assignmentDTO.getSubVillageIds() != null && !assignmentDTO.getSubVillageIds().isEmpty()) {
            assignSubVillagesToSs(ss.getId(), assignmentDTO.getSubVillageIds());
        }

        // 7. Return DTO with sub-villages
        return buildShasthyaShebikaDTO(ss, assignmentDTO.getSubVillageIds());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ShasthyaShebikaDTO updateShasthyaShebika(Long id, ShasthyaShebikaAssignmentDTO assignmentDTO) {
        // 1. Find existing SS
        ShasthyaShebika existingSs = shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(id);
        if (existingSs == null) {
            throw new DataNotFoundException(1010);
        }

        // 2. Validate SS ID format if changed
        if (!existingSs.getSsId().equals(assignmentDTO.getSsId())) {
            validateSsId(assignmentDTO.getSsId());
            // Check if new SS ID is available for this SK user
            if (!isSsIdAvailableForSk(assignmentDTO.getSsId(), assignmentDTO.getShasthyaKormiId())) {
                throw new DataConflictException(1016, "SS ID already assigned to this SK user");
            }
        }

        // 3. Validate sub-villages if provided
        if (assignmentDTO.getSubVillageIds() != null && !assignmentDTO.getSubVillageIds().isEmpty()) {
            validateSubVillagesExist(assignmentDTO.getSubVillageIds());
            
            // Get currently assigned sub-villages for this SS
            List<SsSubVillage> currentAssignments = ssSubVillageRepository
                    .findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(id);
            List<Long> currentSubVillageIds = currentAssignments.stream()
                    .map(SsSubVillage::getSubVillageId)
                    .toList();

            // Find sub-villages that are being newly assigned
            List<Long> newSubVillageIds = assignmentDTO.getSubVillageIds().stream()
                    .filter(subVillageId -> !currentSubVillageIds.contains(subVillageId))
                    .toList();

            // Check if new sub-villages are available
            if (!newSubVillageIds.isEmpty()) {
                List<Long> unavailableSubVillages = getUnavailableSubVillageIds(newSubVillageIds);
                if (!unavailableSubVillages.isEmpty()) {
                    throw new DataConflictException(1016, "Sub-villages already assigned: " + unavailableSubVillages);
                }
            }
        }

        // 4. Update SS entity
        existingSs.setName(assignmentDTO.getName());
        existingSs.setPhoneNumber(assignmentDTO.getPhoneNumber());
        existingSs.setSsId(assignmentDTO.getSsId());
        existingSs.setShasthyaKormiId(assignmentDTO.getShasthyaKormiId());
        existingSs.setUpdatedBy(UserContextHolder.getUserDto().getId());

        existingSs = shasthyaShebikaRepository.save(existingSs);

        // 5. Update sub-village assignments
        if (assignmentDTO.getSubVillageIds() != null) {
            updateSubVillageAssignments(id, assignmentDTO.getSubVillageIds());
        }

        // 6. Return updated DTO
        return buildShasthyaShebikaDTO(existingSs, assignmentDTO.getSubVillageIds());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, List<ShasthyaShebikaDTO>> getByShasthyaKormiId(List<Long> skUserIds) {
        if (skUserIds == null || skUserIds.isEmpty()) {
            return Collections.emptyMap();
        }

        // Fetch all SS for the given SK user IDs
        List<ShasthyaShebika> ssList = shasthyaShebikaRepository
                .findByShasthyaKormiIdInAndIsActiveTrueAndIsDeletedFalse(skUserIds);

        // Group by SK user ID
        Map<Long, List<ShasthyaShebikaDTO>> result = new HashMap<>();
        for (Long skUserId : skUserIds) {
            result.put(skUserId, new ArrayList<>());
        }

        // Build DTOs with sub-villages
        for (ShasthyaShebika ss : ssList) {
            List<Long> subVillageIds = getSubVillageIdsForSs(ss.getId());
            ShasthyaShebikaDTO dto = buildShasthyaShebikaDTO(ss, subVillageIds);
            result.get(ss.getShasthyaKormiId()).add(dto);
        }

        return result;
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

        // Fetch sub-village details
        return subVillageService.getSubVillagesByIds(subVillageIds);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void removeShasthyaShebika(List<Long> ssIds) {
        if (ssIds == null || ssIds.isEmpty()) {
            return;
        }

        Long userId = UserContextHolder.getUserDto().getId();

        // Bulk soft delete SS records using query-based update
        shasthyaShebikaRepository.softDeleteByIds(ssIds, userId);

        // Bulk soft delete SS-sub-village assignments using query-based update
        ssSubVillageRepository.softDeleteByShasthyaShebikaIds(ssIds, userId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isSsIdAvailableForSk(String ssId, Long skUserId) {
        if (ssId == null || skUserId == null) {
            return false;
        }

        Optional<ShasthyaShebika> existing = shasthyaShebikaRepository
                .findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse(ssId, skUserId);

        return existing.isEmpty();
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
                .findBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse(subVillageIds);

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
                .findBySubVillageIdAndIsActiveTrueAndIsDeletedFalse(subVillageId);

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
     *
     * @param subVillageIds List of sub-village IDs to validate.
     * @throws DataNotFoundException if any sub-village doesn't exist or is inactive.
     */
    private void validateSubVillagesExist(List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return;
        }

        for (Long subVillageId : subVillageIds) {
            SubVillageDTO subVillage = subVillageService.getSubVillageDetailsBySubVillageId(subVillageId);
            if (subVillage == null) {
                throw new DataNotFoundException(1010, "Sub-village not found: " + subVillageId);
            }
        }
    }

    /**
     * Assigns sub-villages to an SS.
     *
     * @param ssId           The SS ID.
     * @param subVillageIds  List of sub-village IDs to assign.
     */
    private void assignSubVillagesToSs(Long ssId, List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return;
        }

        List<SsSubVillage> assignments = new ArrayList<>();
        Long userId = UserContextHolder.getUserDto().getId();
        Long tenantId = UserSelectedTenantContextHolder.get();

        for (Long subVillageId : subVillageIds) {
            // Double-check availability before assignment (defense in depth)
            if (!isSubVillageAvailable(subVillageId)) {
                throw new DataConflictException(1016,
                        "Sub-village " + subVillageId + " is already assigned to another SS");
            }

            SsSubVillage assignment = new SsSubVillage();
            assignment.setShasthyaShebikaId(ssId);
            assignment.setSubVillageId(subVillageId);
            assignment.setActive(true);
            assignment.setDeleted(false);
            assignment.setTenantId(tenantId);
            assignment.setCreatedBy(userId);
            assignment.setUpdatedBy(userId);
            assignments.add(assignment);
        }

        ssSubVillageRepository.saveAll(assignments);
    }

    /**
     * Updates sub-village assignments for an SS.
     * Removes old assignments and creates new ones.
     *
     * @param ssId           The SS ID.
     * @param subVillageIds  List of new sub-village IDs to assign.
     */
    private void updateSubVillageAssignments(Long ssId, List<Long> subVillageIds) {
        // Get current sub-village IDs using projection query (performance optimization)
        List<Long> currentSubVillageIds = ssSubVillageRepository
                .findSubVillageIdsByShasthyaShebikaId(ssId);

        // Find sub-villages to remove (in current but not in new)
        List<Long> toRemove = currentSubVillageIds.stream()
                .filter(id -> !subVillageIds.contains(id))
                .toList();

        // Find sub-villages to add (in new but not in current)
        List<Long> toAdd = subVillageIds.stream()
                .filter(id -> !currentSubVillageIds.contains(id))
                .toList();

        // Soft delete removed assignments
        // Note: We need to load entities here to update them, but only for removals
        if (!toRemove.isEmpty()) {
            Long userId = UserContextHolder.getUserDto().getId();
            // Load only the assignments we need to remove
            List<SsSubVillage> assignmentsToRemove = ssSubVillageRepository
                    .findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(ssId)
                    .stream()
                    .filter(assignment -> toRemove.contains(assignment.getSubVillageId()))
                    .toList();

            for (SsSubVillage assignment : assignmentsToRemove) {
                assignment.setActive(false);
                assignment.setDeleted(true);
                assignment.setUpdatedBy(userId);
            }
            ssSubVillageRepository.saveAll(assignmentsToRemove);
        }

        // Add new assignments
        if (!toAdd.isEmpty()) {
            assignSubVillagesToSs(ssId, toAdd);
        }
    }

    /**
     * Gets sub-village IDs assigned to an SS.
     * <p>
     * Uses projection query for better performance (only retrieves IDs, not full entities).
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
     * @param ss             The ShasthyaShebika entity.
     * @param subVillageIds  List of sub-village IDs (optional, if null will be fetched).
     * @return ShasthyaShebikaDTO with sub-villages populated.
     */
    private ShasthyaShebikaDTO buildShasthyaShebikaDTO(ShasthyaShebika ss, List<Long> subVillageIds) {
        ShasthyaShebikaDTO dto = modelMapper.map(ss, ShasthyaShebikaDTO.class);

        // Fetch sub-villages if IDs provided, otherwise fetch from database
        if (subVillageIds != null && !subVillageIds.isEmpty()) {
            dto.setSubVillages(subVillageService.getSubVillagesByIds(subVillageIds));
        } else {
            List<Long> ids = getSubVillageIdsForSs(ss.getId());
            if (!ids.isEmpty()) {
                dto.setSubVillages(subVillageService.getSubVillagesByIds(ids));
            }
        }

        // Note: shasthyaKormiName will be populated at controller level via UserServiceApiInterface
        // if needed for display purposes

        return dto;
    }
}


package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.SsSubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

/**
 * <p>
 * The SubVillageServiceImpl class is a service implementation that handles sub village operations
 * including code generation, validation, and retrieval.
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 05, 2026
 */
@Service
public class SubVillageServiceImpl implements SubVillageService {

    private static final String CODE_PREFIX = "V";
    private static final int CODE_LENGTH = 4;
    private static final int MAX_SEQUENCE = 999;
    private static final Pattern VALID_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9 -]+$");
    private static final int MAX_VILLAGE_IDS = 1000;

    private final SubVillageRepository subVillageRepository;
    private final SsSubVillageRepository ssSubVillageRepository;
    private final UserRepository userRepository;

    public SubVillageServiceImpl(SubVillageRepository subVillageRepository,
                                 SsSubVillageRepository ssSubVillageRepository,
                                 UserRepository userRepository) {
        this.subVillageRepository = subVillageRepository;
        this.ssSubVillageRepository = ssSubVillageRepository;
        this.userRepository = userRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SubVillageDTO getSubVillageDetailsBySubVillageId(Long id) {
        SubVillage subVillage = subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id);
        if (subVillage == null) {
            return null;
        }
        ModelMapper mapper = new ModelMapper();
        SubVillageDTO dto = mapper.map(subVillage, SubVillageDTO.class);
        // Populate SS information in sub-village response
        populateShasthyaShebikaInfo(List.of(dto));
        return dto;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String generateSubVillageCode(Long villageId) {
        if (villageId == null) {
            throw new IllegalArgumentException("Village ID cannot be null");
        }

        // Get all existing codes for this village
        List<String> existingCodes = subVillageRepository.findCodesByVillageId(villageId);

        // Find the next available sequence number
        int nextSequence = findNextAvailableSequence(existingCodes);

        if (nextSequence > MAX_SEQUENCE) {
            throw new IllegalStateException("Maximum sequence number reached for village: " + villageId);
        }

        // Generate code in format V001, V002, V003, etc.
        return String.format("%s%03d", CODE_PREFIX, nextSequence);
    }

    /**
     * Finds the next available sequence number by analyzing existing codes.
     * <p>
     * This method extracts numeric sequences from existing codes (e.g., V001 -> 1, V002 -> 2)
     * and finds the next available number. If no codes exist, it returns 1.
     * </p>
     *
     * @param existingCodes List of existing sub village codes for the village.
     * @return The next available sequence number (starting from 1).
     */
    private int findNextAvailableSequence(List<String> existingCodes) {
        if (existingCodes == null || existingCodes.isEmpty()) {
            return 1;
        }

        // Extract sequence numbers from existing codes
        // Codes should be in format V001, V002, etc.
        int maxSequence = 0;
        for (String code : existingCodes) {
            if (code != null && code.length() == CODE_LENGTH && code.startsWith(CODE_PREFIX)) {
                try {
                    String sequencePart = code.substring(1); // Remove 'V' prefix
                    int sequence = Integer.parseInt(sequencePart);
                    if (sequence > maxSequence) {
                        maxSequence = sequence;
                    }
                } catch (NumberFormatException _) {
                    // Skip invalid codes that don't match the pattern
                    continue;
                }
            }
        }

        // Return next available sequence
        return maxSequence + 1;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isValidSubVillageCode(String code) {
        if (code == null || code.isEmpty()) {
            return false;
        }
        return VALID_CODE_PATTERN.matcher(code).matches();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCodeExists(String code, Long villageId) {
        if (code == null || villageId == null) {
            return false;
        }
        return subVillageRepository.existsByCodeAndVillageId(code, villageId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SubVillageDTO> getSubVillages(DataRequestDTO request) {
        List<Long> villageIds = sanitizeVillageIds(request.getVillageIds());
        List<SubVillage> subVillages;

        if (villageIds != null && !villageIds.isEmpty()) {
            subVillages = subVillageRepository.getSubVillagesByVillageIdsFilter(
                    request.getCountryId(),
                    request.getDistrictId(),
                    request.getChiefdomId(),
                    villageIds,
                    request.getSearchTerm());
        } else {
            subVillages = subVillageRepository.getSubVillages(
                    request.getCountryId(),
                    request.getDistrictId(),
                    request.getChiefdomId(),
                    request.getVillageId(),
                    request.getSearchTerm());
        }

        List<SubVillageDTO> subVillageResponse = new ArrayList<>();
        if (!Objects.isNull(subVillages) && !subVillages.isEmpty()) {
            ModelMapper mapper = new ModelMapper();
            subVillageResponse = mapper.map(subVillages, new TypeToken<List<SubVillageDTO>>() {
            }.getType());
        }
        // Populate SS information in sub-village responses
        populateShasthyaShebikaInfo(subVillageResponse);
        return subVillageResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SubVillageDTO> getSubVillagesByVillageId(Long villageId, String searchTerm) {
        List<SubVillage> subVillages = subVillageRepository.getSubVillagesByVillageId(villageId, searchTerm);
        List<SubVillageDTO> subVillageResponse = new ArrayList<>();
        if (!Objects.isNull(subVillages) && !subVillages.isEmpty()) {
            ModelMapper mapper = new ModelMapper();
            subVillageResponse = mapper.map(subVillages, new TypeToken<List<SubVillageDTO>>() {
            }.getType());
        }
        // Populate SS information in sub-village responses
        populateShasthyaShebikaInfo(subVillageResponse);
        return subVillageResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SubVillageDTO> getSubVillagesByIds(List<Long> ids) {
        List<SubVillageDTO> subVillageResponse = getSubVillageBasicsByIds(ids);
        populateShasthyaShebikaInfo(subVillageResponse);
        return subVillageResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SubVillageDTO> getSubVillageBasicsByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object[]> results = subVillageRepository.getSubVillagesByIds(ids);
        List<SubVillageDTO> subVillageResponse = new ArrayList<>();
        if (!Objects.isNull(results) && !results.isEmpty()) {
            for (Object[] result : results) {
                SubVillageDTO dto = new SubVillageDTO();
                dto.setId((Long) result[0]);
                dto.setName((String) result[1]);
                dto.setCode((String) result[2]);
                dto.setType((String) result[3]);
                dto.setVillageId((Long) result[4]);
                dto.setCountryId((Long) result[5]);
                dto.setDistrictId((Long) result[6]);
                dto.setChiefdomId((Long) result[7]);
                dto.setChiefdomCode((String) result[8]);
                dto.setDistrictCode((String) result[9]);
                subVillageResponse.add(dto);
            }
        }
        return subVillageResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SubVillageDTO> getUnlinkedSubVillages(DataRequestDTO request) {
        List<SubVillage> subVillages = subVillageRepository.getUnlinkedSubVillages(
                request.getCountryId(), 
                request.getDistrictId(), 
                request.getChiefdomId(),
                request.getVillageId(),
                request.getHealthFacilityId(), 
                request.getSearchTerm());
        List<SubVillageDTO> subVillageResponse = new ArrayList<>();
        if (!Objects.isNull(subVillages) && !subVillages.isEmpty()) {
            ModelMapper mapper = new ModelMapper();
            subVillageResponse = mapper.map(subVillages, new TypeToken<List<SubVillageDTO>>() {
            }.getType());
        }
        return subVillageResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, List<SubVillageDTO>> getSubVillagesByVillageIds(List<Long> villageIds) {
        Map<Long, List<SubVillageDTO>> resultMap = new HashMap<>();
        if (villageIds == null || villageIds.isEmpty()) {
            return resultMap;
        }
        
        // Initialize map with empty lists for all village IDs
        for (Long villageId : villageIds) {
            resultMap.put(villageId, new ArrayList<>());
        }
        
        // Fetch all sub villages for the given village IDs
        List<SubVillage> allSubVillages = subVillageRepository.getSubVillagesByVillageIds(villageIds);
        
        if (allSubVillages != null && !allSubVillages.isEmpty()) {
            ModelMapper mapper = new ModelMapper();
            // Group sub villages by village ID
            for (SubVillage subVillage : allSubVillages) {
                Long villageId = subVillage.getVillageId();
                if (villageId != null && resultMap.containsKey(villageId)) {
                    SubVillageDTO dto = mapper.map(subVillage, SubVillageDTO.class);
                    resultMap.get(villageId).add(dto);
                }
            }
        }

        return resultMap;
    }

    /**
     * Populates SS information in SubVillageDTO list.
     * <p>
     * Uses batch query for performance optimization. This method fetches SS assignments
     * for all sub-villages in a single database query and populates the SS information
     * fields (assignedShasthyaShebikaId, assignedShasthyaShebikaName, assignedShasthyaShebikaSsId,
     * assignedShasthyaShebikaIsActive) in each SubVillageDTO.
     * For each sub-village, this method checks if it has an active Shasthya Shebika linked
     * via the ss_sub_village junction table. If linked, the SS ID is set on the DTO;
     * otherwise, it remains null. The active-status field is {@code true} when at least one
     * active assignment exists, {@code false} when only inactive assignments exist, and
     * {@code null} when no assignments exist.
     * </p>
     *
     * @param subVillages List of SubVillageDTO to populate with SS information
     */
    private void populateShasthyaShebikaInfo(List<SubVillageDTO> subVillages) {
        if (subVillages == null || subVillages.isEmpty()) {
            return;
        }

        // Extract sub-village IDs
        List<Long> subVillageIds = subVillages.stream()
            .map(SubVillageDTO::getId)
            .filter(Objects::nonNull)
            .toList();

        if (subVillageIds.isEmpty()) {
            return;
        }

        // Batch fetch SS information and assignment active-status for all sub-villages
        Map<Long, ShasthyaShebika> ssMap = ssSubVillageRepository
            .findShasthyaShebikaBySubVillageIds(subVillageIds);
        Map<Long, Boolean> activeAssignmentMap = ssSubVillageRepository
            .findHasActiveAssignmentBySubVillageIds(subVillageIds);

        // Batch fetch the SK users the assigned SS belong to (including inactive/deleted users,
        // so consumers can surface anomalies such as villages held by a removed SK's SS)
        List<Long> kormiIds = ssMap.values().stream()
            .map(ShasthyaShebika::getShasthyaKormiId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        Map<Long, User> kormiUserMap = kormiIds.isEmpty() ? Map.of()
            : userRepository.findAllById(kormiIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        // Populate SS and SK info in each SubVillageDTO
        subVillages.forEach(subVillage -> {
            ShasthyaShebika ss = ssMap.get(subVillage.getId());
            Boolean hasActiveAssignment = activeAssignmentMap.get(subVillage.getId());
            if (ss != null) {
                subVillage.setAssignedShasthyaShebikaId(ss.getId());
                subVillage.setAssignedShasthyaShebikaName(ss.getName());
                subVillage.setAssignedShasthyaShebikaSsId(ss.getSsId());
                subVillage.setAssignedShasthyaShebikaIsActive(hasActiveAssignment);
                subVillage.setAssignedShasthyaShebikaIsDeleted(ss.isDeleted());
                User kormiUser = ss.getShasthyaKormiId() == null ? null : kormiUserMap.get(ss.getShasthyaKormiId());
                if (kormiUser != null) {
                    subVillage.setAssignedShasthyaKormiId(kormiUser.getId());
                    subVillage.setAssignedShasthyaKormiName(formatUserDisplayName(kormiUser));
                    subVillage.setAssignedShasthyaKormiIsActive(kormiUser.isActive());
                    subVillage.setAssignedShasthyaKormiIsDeleted(kormiUser.isDeleted());
                }
            } else if (hasActiveAssignment != null) {
                subVillage.setAssignedShasthyaShebikaIsActive(hasActiveAssignment);
            }
        });

        populatePreviousAssignmentInfo(subVillages, subVillageIds);
    }

    /**
     * Builds a display name from a user's first and last name.
     *
     * @param user The user entity.
     * @return The trimmed "first last" display name (empty string when both names are missing).
     */
    private String formatUserDisplayName(User user) {
        return java.util.stream.Stream.of(user.getFirstName(), user.getLastName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "))
                .trim();
    }

    /**
     * Populates previous-assignment history for sub-villages that currently have no active SS
     * assignment. For each such sub-village that was previously assigned, the most recent
     * historical {@code ss_sub_village} row (by {@code updated_at}) determines the previous SS,
     * its active/deleted status and the unassignment time.
     *
     * @param subVillages   The sub-village DTOs to enrich (already populated with current assignment info).
     * @param subVillageIds The corresponding sub-village IDs.
     */
    private void populatePreviousAssignmentInfo(List<SubVillageDTO> subVillages, List<Long> subVillageIds) {
        // Only sub-villages with no current active assignment can have a "previous" assignment
        boolean anyUnassigned = subVillages.stream().anyMatch(sv -> sv.getAssignedShasthyaShebikaId() == null);
        if (!anyUnassigned) {
            return;
        }

        List<Object[]> rows = ssSubVillageRepository.findPreviousAssignmentsBySubVillageIdsRaw(subVillageIds);
        if (rows == null || rows.isEmpty()) {
            return;
        }

        Map<Long, Object[]> latestBySubVillageId = latestAssignmentBySubVillageId(rows);

        // Batch fetch the SK users the previous SS belong to (may differ from the current SK,
        // e.g. after a migration reshuffle) so the previous SK can be shown for context
        Set<Long> previousKormiIds = latestBySubVillageId.values().stream()
                .map(row -> ((ShasthyaShebika) row[1]).getShasthyaKormiId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> previousKormiUserMap = previousKormiIds.isEmpty() ? Map.of()
                : userRepository.findAllById(previousKormiIds).stream()
                        .collect(Collectors.toMap(User::getId, user -> user));

        subVillages.forEach(subVillage -> {
            if (subVillage.getAssignedShasthyaShebikaId() != null) {
                return;
            }
            Object[] row = latestBySubVillageId.get(subVillage.getId());
            if (row == null) {
                return;
            }
            applyPreviousAssignment(subVillage, row, previousKormiUserMap);
        });
    }

    /**
     * Keeps the most recent historical assignment row per sub-village (by updatedAt).
     *
     * @param rows raw {@code [subVillageId, ShasthyaShebika, updatedAt]} rows
     * @return the latest row keyed by sub-village id
     */
    private Map<Long, Object[]> latestAssignmentBySubVillageId(List<Object[]> rows) {
        Map<Long, Object[]> latestBySubVillageId = new HashMap<>();
        for (Object[] row : rows) {
            Long subVillageId = (Long) row[0];
            java.util.Date updatedAt = (java.util.Date) row[2];
            Object[] existing = latestBySubVillageId.get(subVillageId);
            java.util.Date existingUpdatedAt = existing == null ? null : (java.util.Date) existing[2];
            if (existing == null || (updatedAt != null
                    && (existingUpdatedAt == null || updatedAt.after(existingUpdatedAt)))) {
                latestBySubVillageId.put(subVillageId, row);
            }
        }
        return latestBySubVillageId;
    }

    /**
     * Copies the previous SS (and, when known, the previous SK) details of a historical assignment row
     * onto the sub-village DTO.
     *
     * @param subVillage           the DTO to populate
     * @param row                  the {@code [subVillageId, ShasthyaShebika, updatedAt]} row
     * @param previousKormiUserMap the previous SK users keyed by user id
     */
    private void applyPreviousAssignment(SubVillageDTO subVillage, Object[] row, Map<Long, User> previousKormiUserMap) {
        ShasthyaShebika ss = (ShasthyaShebika) row[1];
        subVillage.setPreviousShasthyaShebikaId(ss.getId());
        subVillage.setPreviousShasthyaShebikaSsId(ss.getSsId());
        subVillage.setPreviousShasthyaShebikaName(ss.getName());
        subVillage.setPreviousShasthyaShebikaIsActive(ss.isActive());
        subVillage.setPreviousShasthyaShebikaIsDeleted(ss.isDeleted());
        subVillage.setPreviousAssignmentUnassignedAt((java.util.Date) row[2]);
        User previousKormi = ss.getShasthyaKormiId() == null ? null
                : previousKormiUserMap.get(ss.getShasthyaKormiId());
        if (previousKormi != null) {
            subVillage.setPreviousShasthyaKormiId(previousKormi.getId());
            subVillage.setPreviousShasthyaKormiName(formatUserDisplayName(previousKormi));
            subVillage.setPreviousShasthyaKormiIsActive(previousKormi.isActive());
            subVillage.setPreviousShasthyaKormiIsDeleted(previousKormi.isDeleted());
        }
    }

    /**
     * Sanitizes a list of village IDs by removing null values and non-positive IDs,
     * and capping the list size to prevent performance issues.
     *
     * @param villageIds The raw list of village IDs from the request.
     * @return A sanitized list, or null if the input is null or becomes empty after filtering.
     */
    private List<Long> sanitizeVillageIds(List<Long> villageIds) {
        if (villageIds == null || villageIds.isEmpty()) {
            return villageIds;
        }

        List<Long> sanitized = villageIds.stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();

        if (sanitized.size() > MAX_VILLAGE_IDS) {
            Logger.logWarn("Village ID list size (" + sanitized.size()
                    + ") exceeds maximum allowed (" + MAX_VILLAGE_IDS + "). Truncating to " + MAX_VILLAGE_IDS + ".");
            sanitized = sanitized.subList(0, MAX_VILLAGE_IDS);
        }

        return sanitized.isEmpty() ? null : sanitized;
    }
}


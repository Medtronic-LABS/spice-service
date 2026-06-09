package com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
import org.springframework.beans.factory.annotation.Autowired;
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
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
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

    @Lazy
    @Autowired
    private ShasthyaShebikaServiceImpl self;

    public ShasthyaShebikaServiceImpl(ShasthyaShebikaRepository shasthyaShebikaRepository,
                                      SsSubVillageRepository ssSubVillageRepository,
                                      SubVillageService subVillageService,
                                      ModelMapper modelMapper,
                                      UserServiceApiInterface userServiceApiInterface) {
        this.shasthyaShebikaRepository = shasthyaShebikaRepository;
        this.ssSubVillageRepository = ssSubVillageRepository;
        this.subVillageService = subVillageService;
        this.modelMapper = modelMapper;
        this.userServiceApiInterface = userServiceApiInterface;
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
                    .getUserById(CommonUtil.getAuthToken(), CommonUtil.getClient(), shasthyaKormiId);

            if (response == null) {
                throw new DataNotFoundException(1010, "Shasthya Kormi user not found with ID: " + shasthyaKormiId);
            }
            SuccessMessage<UserResponseDTO> responseBody = response.getBody();
            if (responseBody == null || responseBody.getEntity() == null) {
                throw new DataNotFoundException(1010, "Shasthya Kormi user not found with ID: " + shasthyaKormiId);
            }

            UserResponseDTO user = modelMapper.map(responseBody.getEntity(), UserResponseDTO.class);

            // Verify user is active
            if (!user.isActive()) {
                throw new DataNotFoundException(1010, "Shasthya Kormi user is not active");
            }

            // Verify user has SHASTIYA_KORMI role
            boolean hasShasthyaKormiRole = user.getRoles() != null && user.getRoles().stream()
                    .anyMatch(role -> SHASTIYA_KORMI.equals(role.getName()));

            if (!hasShasthyaKormiRole) {
                throw new BadRequestException(1011, "User does not have SHASTIYA_KORMI role");
            }
            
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
            List<Long> unavailableSubVillages = getUnavailableSubVillageIds(assignmentDTO.getSubVillageIds());
            if (!unavailableSubVillages.isEmpty()) {
                throw new DataConflictException(10221, unavailableSubVillages.toString());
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
            assignSubVillagesToSs(ss.getId(), assignmentDTO.getSubVillageIds());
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
        if (assignmentDTO.getSubVillageIds() != null && !assignmentDTO.getSubVillageIds().isEmpty()) {
            validateSubVillagesExist(assignmentDTO.getSubVillageIds());
            
            // Get current non-deleted assignments (active + inactive) to align with reconciliation logic.
            List<Long> currentSubVillageIds = ssSubVillageRepository
                    .findSubVillageIdsByShasthyaShebikaIdIncludingInactive(id);

            // Find sub-villages that are being newly assigned
            List<Long> newSubVillageIds = assignmentDTO.getSubVillageIds().stream()
                    .filter(subVillageId -> !currentSubVillageIds.contains(subVillageId))
                    .toList();

            // Check if new sub-villages are available
            if (!newSubVillageIds.isEmpty()) {
                List<Long> unavailableSubVillages = getUnavailableSubVillageIds(newSubVillageIds);
                if (!unavailableSubVillages.isEmpty()) {
                    throw new DataConflictException(10221, unavailableSubVillages.toString());
                }
            }
        }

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
            updateSubVillageAssignments(id, assignmentDTO.getSubVillageIds());
        }

        // 7. Return updated DTO
        return buildShasthyaShebikaDTO(existingSs, assignmentDTO.getSubVillageIds());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<Long, List<ShasthyaShebikaDTO>> getByShasthyaKormiIdList(List<Long> shasthyaKormiIds) {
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

        if (ssList.isEmpty()) {
            return result;
        }

        // Batch fetch all sub-village assignments for all SS (Fix N+1 query problem)
        List<Long> ssIds = ssList.stream()
                .map(ShasthyaShebika::getId)
                .toList();
        List<SsSubVillage> allAssignments = ssSubVillageRepository
                .findByShasthyaShebikaIdInAndIsActiveTrueAndIsDeletedFalse(ssIds);

        // Group assignments by SS ID
        Map<Long, List<Long>> ssToSubVillageMap = allAssignments.stream()
                .collect(Collectors.groupingBy(
                        SsSubVillage::getShasthyaShebikaId,
                        Collectors.mapping(SsSubVillage::getSubVillageId, Collectors.toList())
                    ));

        // Build DTOs with sub-villages
        for (ShasthyaShebika ss : ssList) {
            List<Long> subVillageIds = ssToSubVillageMap.getOrDefault(ss.getId(), Collections.emptyList());
            ShasthyaShebikaDTO dto = buildShasthyaShebikaDTO(ss, subVillageIds);
            result.get(ss.getShasthyaKormiId()).add(dto);
        }

        return result;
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

        // Fetch sub-village details
        return subVillageService.getSubVillagesByIds(subVillageIds);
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

        // Bulk soft delete SS records using query-based update
        shasthyaShebikaRepository.softDeleteByIds(ssIds, userId);

        // Bulk soft delete SS-sub-village assignments using query-based update
        ssSubVillageRepository.softDeleteByShasthyaShebikaIds(ssIds, userId);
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
        int ssUpdated = shasthyaShebikaRepository.activateOrDeactivateByIds(distinctIds, isActive, userId);
        if (ssUpdated != distinctIds.size()) {
            throw new DataNotFoundException(1010, "One or more Shasthya Shebika could not be updated");
        }
        ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(distinctIds, isActive, userId);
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
        ssSubVillageRepository.softDeleteByHealthFacilityOrganizationId(tenantId, userId);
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
            syncShebikasForKormi(kormiUserId, items);
            List<ShasthyaShebikaDTO> shebikaDtos = getByShasthyaKormiId(kormiUserId);
            Logger.logInfo("createOrUpdateKormiWithShebikas: success, kormiUserId=" + kormiUserId
                    + ", shebikasReturned=" + shebikaDtos.size());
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
                        request.getShasthyaKormi()).getBody();
                Logger.logInfo("createOrUpdateKormiWithShebikas: Kormi user update API returned");
                return kormiUser;
            }
            UserResponseDTO kormiUser = userServiceApiInterface.addAdmin(
                    CommonUtil.getAuthToken(),
                    CommonUtil.getAuthCookie(),
                    UserContextHolder.getUserDto().getClient(),
                    request.getShasthyaKormi()).getBody();
            Logger.logInfo("createOrUpdateKormiWithShebikas: Kormi user create API returned");
            return kormiUser;
        } catch (Exception e) {
            Logger.logError("createOrUpdateKormiWithShebikas: failed to create/update Kormi user, username="
                    + request.getShasthyaKormi().getUsername() + ", error=" + e.getMessage(), e);
            throw e;
        }
    }

    private void syncShebikasForKormi(Long kormiUserId, List<ShasthyaShebikaItemDTO> items) {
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
        applyBulkShebikaSync(toCreate, toUpdate, kormiUserId);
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
        List<Long> toDeactivate = currentList.stream()
                .filter(ShasthyaShebika::isActive)
                .map(ShasthyaShebika::getId)
                .filter(id -> !payloadIds.contains(id))
                .toList();
        if (!toDeactivate.isEmpty()) {
            Logger.logInfo("createOrUpdateKormiWithShebikas: deactivating " + toDeactivate.size()
                    + " active shebikas not in payload, ids=" + toDeactivate);
            self.activateOrDeactivateShasthyaShebika(toDeactivate, false);
        }

        List<Long> toSoftDelete = currentList.stream()
                .filter(ss -> !ss.isActive())
                .map(ShasthyaShebika::getId)
                .filter(id -> !payloadIds.contains(id))
                .toList();
        if (!toSoftDelete.isEmpty()) {
            Logger.logInfo("createOrUpdateKormiWithShebikas: soft-deleting " + toSoftDelete.size()
                    + " inactive shebikas not in payload, ids=" + toSoftDelete);
            self.removeShasthyaShebika(toSoftDelete);
        }
    }

    private void applyBulkShebikaSync(List<ShasthyaShebikaAssignmentDTO> toCreate,
                                      List<ShasthyaShebikaItemDTO> toUpdate,
                                      Long kormiUserId) {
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
                self.createShasthyaShebikasBulk(toCreate, deactivatedEntityIds);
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
        return dto;
    }

    /**
     * Creates multiple Shasthya Shebikas in one bulk save, then assigns sub-villages per SS.
     * Validates all assignments (SS ID format, uniqueness, sub-villages) before saving.
     */
    @Transactional
    protected void createShasthyaShebikasBulk(List<ShasthyaShebikaAssignmentDTO> assignments,
            Set<Long> ignoreEntityIdsForSsIdCheck) {
        if (assignments == null || assignments.isEmpty()) {
            return;
        }
        Set<Long> ignoreIds = ignoreEntityIdsForSsIdCheck != null ? ignoreEntityIdsForSsIdCheck : Collections.emptySet();
        validateBulkCreateAssignments(assignments, ignoreIds);
        validateBulkSubVillageUniqueness(assignments);

        Long tenantId = UserSelectedTenantContextHolder.get();
        Long userId = getUserIdFromContext();
        List<ShasthyaShebika> entities = buildShebikaEntitiesForBulkCreate(assignments, tenantId, userId);
        shasthyaShebikaRepository.saveAll(entities);
        assignSubVillagesForBulkCreate(entities, assignments);
    }

    private void validateBulkCreateAssignments(List<ShasthyaShebikaAssignmentDTO> assignments, Set<Long> ignoreIds) {
        Long kormiUserId = assignments.get(0).getShasthyaKormiId();
        for (ShasthyaShebikaAssignmentDTO dto : assignments) {
            validateAssignmentDTO(dto);
            validateSsId(dto.getSsId());
        }
        validateShasthyaKormiUserExists(kormiUserId);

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
                assignSubVillagesToSs(entities.get(i).getId(), subVillageIds);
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
            shasthyaShebikaRepository.activateOrDeactivateByIds(shallowActivateIds, true, userIdForActivation);
            ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(shallowActivateIds, false, userIdForActivation);
        }
    }

    private void syncSubVillageAssignmentsForBulkUpdate(List<ShasthyaShebikaItemDTO> updateItems,
            Map<Long, Boolean> oldActive) {
        for (ShasthyaShebikaItemDTO item : updateItems) {
            boolean newA = item.getIsActive() != null ? item.getIsActive() : Boolean.TRUE.equals(oldActive.get(item.getId()));
            if (newA && item.getSubVillageIds() != null) {
                updateSubVillageAssignments(item.getId(), item.getSubVillageIds());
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
     * Uses batch fetch to avoid N+1 query problem.
     *
     * @param subVillageIds List of sub-village IDs to validate.
     * @throws DataNotFoundException if any sub-village doesn't exist or is inactive.
     */
    private void validateSubVillagesExist(List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return;
        }

        // Batch fetch all sub-villages at once
        List<SubVillageDTO> subVillages = subVillageService.getSubVillagesByIds(subVillageIds);
        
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
    private void assignSubVillagesToSs(Long ssId, List<Long> subVillageIds) {
        if (subVillageIds == null || subVillageIds.isEmpty()) {
            return;
        }

        List<SsSubVillage> assignments = new ArrayList<>();
        Long userId = getUserIdFromContext();
        Long tenantId = UserSelectedTenantContextHolder.get();

        for (Long subVillageId : subVillageIds) {
            // Double-check availability before assignment (defense in depth)
            if (!isSubVillageAvailable(subVillageId)) {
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
    private void updateSubVillageAssignments(Long ssId, List<Long> subVillageIds) {
        Set<Long> requestedSubVillageIds = new HashSet<>(subVillageIds);
        List<SsSubVillage> existingAssignments = ssSubVillageRepository
                .findByShasthyaShebikaIdAndIsDeletedFalse(ssId);
        Long userId = getUserIdFromContext();

        // Reactivate assignments still in the request; soft-delete those removed from the payload.
        List<SsSubVillage> assignmentsToUpdate = new ArrayList<>();
        Set<Long> reconciledSubVillageIds = new HashSet<>();
        for (SsSubVillage assignment : existingAssignments) {
            Long subVillageId = assignment.getSubVillageId();
            if (requestedSubVillageIds.contains(subVillageId)) {
                reconciledSubVillageIds.add(subVillageId);
                if (!assignment.isActive()) {
                    assignment.setActive(true);
                    assignment.setUpdatedBy(userId);
                    assignmentsToUpdate.add(assignment);
                }
            } else {
                assignment.setActive(false);
                assignment.setDeleted(true);
                assignment.setUpdatedBy(userId);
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
            assignSubVillagesToSs(ssId, toAdd);
        }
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

        // Fetch sub-villages if IDs provided, otherwise fetch from database
        if (subVillageIds != null && !subVillageIds.isEmpty()) {
            dto.setSubVillages(subVillageService.getSubVillagesByIds(subVillageIds));
        } else {
            List<Long> ids = ss.isActive()
                    ? getSubVillageIdsForSs(ss.getId())
                    : ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(ss.getId());
            if (!ids.isEmpty()) {
                dto.setSubVillages(subVillageService.getSubVillagesByIds(ids));
            }
        }

        // Note: shasthyaKormiName will be populated at controller level via
        // UserServiceApiInterface
        // if needed for display purposes

        return dto;
    }

    /**
     * Gets the user ID from UserContextHolder with null safety check.
     *
     * @return The user ID from context.
     * @throws BadRequestException if user context is not available.
     */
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
    }
}

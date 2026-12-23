package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.adminservice.model.dto.BranchByRegionRequest;
import org.apache.commons.lang3.StringUtils;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.model.dto.BranchResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.message.ErrorCode;
import com.mdtlabs.coreplatform.adminservice.repository.BranchRepository;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserBranchRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.BranchService;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchListRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Branch;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * Implementation of Branch CRUD, list with search/pagination, and listByUser.
 * Branch form uses District and Upazila (chiefdom) only.
 * <p>
 * Geo-scoped users (UHIS-3796) see and change only branches inside their scope: their districts for District- and
 * Division-scoped users (DSO, HO, Divisional Manager), their upazilas for chiefdom-scoped users. Unscoped users
 * (Super Admin) are unchanged. {@code listByUser} is not scoped: it returns the caller's own branch tags.
 * </p>
 */
@Service
public class BranchServiceImpl implements BranchService {

    private final BranchRepository branchRepository;
    private final UserBranchRepository userBranchRepository;
    private final DistrictRepository districtRepository;
    private final ChiefdomRepository chiefdomRepository;
    private final VillageRepository villageRepository;
    private final ModelMapper modelMapper;
    private final GeoScopeService geoScopeService;

    public BranchServiceImpl(BranchRepository branchRepository,
                             UserBranchRepository userBranchRepository,
                             DistrictRepository districtRepository,
                             ChiefdomRepository chiefdomRepository,
                             VillageRepository villageRepository,
                             ModelMapper modelMapper,
                             GeoScopeService geoScopeService) {
        this.branchRepository = branchRepository;
        this.userBranchRepository = userBranchRepository;
        this.districtRepository = districtRepository;
        this.chiefdomRepository = chiefdomRepository;
        this.villageRepository = villageRepository;
        this.modelMapper = modelMapper;
        this.geoScopeService = geoScopeService;

        this.modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
    }

    @Override
    @Transactional
    public BranchDTO createBranch(BranchRequestDTO request) {
        if (Objects.isNull(request)) {
            throw new BadRequestException(1003);
        }
        normalizeRequest(request);
        validateBranchRequest(request);
        geoScopeService.assertDistrictAndChiefdomAccessible(request.getDistrictId(), request.getChiefdomId());

        if (branchRepository.existsByCodeIgnoreCaseAndIsDeletedFalse(
                request.getCode().trim())) {
            Logger.logError("Branch code already exists for  code: " + request.getCode());
            throw new DataConflictException(ErrorCode.BRANCH_CODE_DUPLICATE.getKey(), request.getCode().trim());
        }
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        Branch branch = modelMapper.map(request, Branch.class);
        branch.setDistrictId(request.getDistrictId());
        branch.setChiefdomId(request.getChiefdomId());
        branch.setActive(java.util.Objects.requireNonNullElse(request.getIsActive(), Boolean.TRUE));
        branch.setDeleted(false);
        setPositionCounts(branch, request);
        branch = branchRepository.save(branch);
        return toDto(branch);
    }

    @Override
    @Transactional
    public BranchDTO updateBranch(BranchRequestDTO request) {
        if (Objects.isNull(request) || Objects.isNull(request.getId())) {
            throw new BadRequestException(1003);
        }
        normalizeRequest(request);
        validateBranchRequest(request);

        Branch existing = branchRepository.findByIdAndIsDeletedFalse(request.getId());
        if (Objects.isNull(existing)) {
            throw new DataNotFoundException(ErrorCode.BRANCH_NOT_FOUND.getKey(), request.getId().toString());
        }
        // both the branch as stored and its new location must be in scope, so a branch cannot be moved out
        geoScopeService.assertDistrictAndChiefdomAccessible(existing.getDistrictId(), existing.getChiefdomId());
        geoScopeService.assertDistrictAndChiefdomAccessible(request.getDistrictId(), request.getChiefdomId());
        if (branchRepository.existsByCodeIgnoreCaseAndIsDeletedFalseAndIdNot(
                request.getCode().trim(),  request.getId())) {
            Logger.logError("Branch code already exists for tenant " +   " code: " + request.getCode());
            throw new DataConflictException(ErrorCode.BRANCH_CODE_DUPLICATE.getKey(), request.getCode().trim());
        }
        modelMapper.getConfiguration().setPropertyCondition(context -> context.getSource() != null);
        modelMapper.map(request, existing);
        existing.setDistrictId(request.getDistrictId());
        existing.setChiefdomId(request.getChiefdomId());
        if (request.getIsActive() != null) {
            existing.setActive(request.getIsActive());
        }
        setPositionCounts(existing, request);
        existing = branchRepository.save(existing);
        return toDto(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public BranchResponseDTO getBranchById(Long id) {
        if (Objects.isNull(id)) {
            throw new BadRequestException(1003);
        }

        Branch branch = branchRepository.findByIdAndIsDeletedFalse(id);
        if (Objects.isNull(branch)) {
            throw new DataNotFoundException(ErrorCode.BRANCH_NOT_FOUND.getKey(), id.toString());
        }
        geoScopeService.assertDistrictAndChiefdomAccessible(branch.getDistrictId(), branch.getChiefdomId());
        return toResponseDto(branch);
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseListDTO<BranchResponseDTO> getBranchList(BranchListRequestDTO request) {
        ResponseListDTO<BranchResponseDTO> response = new ResponseListDTO<>();
        response.setTotalCount(0L);
        response.setData(new ArrayList<>());
        if (request == null) {
            return response;
        }
        if (StringUtils.isNotBlank(request.getSearchTerm())
                && !CommonUtil.isValidSearchData(request.getSearchTerm(), Constants.SEARCH_TERM)) {
            return response;
        }

        String searchTerm = StringUtils.isNotBlank(request.getSearchTerm()) ? request.getSearchTerm().strip().toLowerCase() : "";
        Pageable pageable = request.getLimit() > 0
                ? Pagination.setPagination(request.getSkip(), request.getLimit(), Constants.UPDATED_AT, Constants.BOOLEAN_FALSE)
                : Pageable.unpaged();
        Long countryId = request.getCountryId();
        List<Long> districtIds = (request.getDistrictIds() != null && !request.getDistrictIds().isEmpty())
                ? request.getDistrictIds() : null;
        List<Long> chiefdomIds = (request.getChiefdomIds() != null && !request.getChiefdomIds().isEmpty())
                ? request.getChiefdomIds() : null;
        ScopedFilter scoped = applyScope(districtIds, chiefdomIds);
        if (scoped.noRows()) {
            return response;
        }
        districtIds = scoped.districtIds();
        chiefdomIds = scoped.chiefdomIds();
        Page<Branch> page;
        if (countryId != null || districtIds != null || chiefdomIds != null) {
            page = branchRepository.findBranchListWithFilters(searchTerm,  countryId, districtIds, chiefdomIds, pageable);
        } else {
            page = branchRepository.findBranchList(searchTerm,  pageable);
        }
        if (page != null && !page.isEmpty()) {
            response.setData(page.getContent().stream().map(this::toResponseDto).toList());
            response.setTotalCount(page.getTotalElements());
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BranchResponseDTO> getBranchesByUser() {
        Long userId = UserContextHolder.getUserDto() != null ? UserContextHolder.getUserDto().getId() : null;

        List<Long> branchIds = userBranchRepository.findBranchIdsByUserId(userId);
        if (branchIds == null || branchIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> set = new HashSet<>(branchIds);
        List<Branch> branches = branchRepository.findByIdInAndIsDeletedFalseOrderByNameAsc(set);
        return branches.stream().map(this::toResponseDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BranchResponseDTO> getBranchesByRegionFilters(BranchByRegionRequest request) {
        if (request == null) {
            return new ArrayList<>();
        }

        List<Long> districtIds = resolveDistrictIdsForRegionFilter(request);
        List<Long> chiefdomIdList = resolveChiefdomIdsForRegionFilter(request);
        if (districtIds == null && chiefdomIdList == null) {
            return new ArrayList<>();
        }
        ScopedFilter scoped = applyScope(districtIds, chiefdomIdList);
        if (scoped.noRows()) {
            return new ArrayList<>();
        }
        districtIds = scoped.districtIds();
        chiefdomIdList = scoped.chiefdomIds();

        Page<Branch> page = branchRepository.findBranchListWithFilters(
                "", null, districtIds, chiefdomIdList, Pageable.unpaged());
        if (page == null || page.isEmpty()) {
            return new ArrayList<>();
        }
        return page.getContent().stream().map(this::toResponseDto).toList();
    }

    private List<Long> resolveDistrictIdsForRegionFilter(BranchByRegionRequest request) {
        boolean hasDistrictIds = request.getDistrictIds() != null && !request.getDistrictIds().isEmpty();
        boolean hasChiefdomIds = request.getChiefdomIds() != null && !request.getChiefdomIds().isEmpty();
        boolean hasUnionIds = request.getUnionIds() != null && !request.getUnionIds().isEmpty();
        boolean prioritizeUnions = hasDistrictIds && hasChiefdomIds && hasUnionIds;
        return !prioritizeUnions && hasDistrictIds ? request.getDistrictIds() : null;
    }

    private List<Long> resolveChiefdomIdsForRegionFilter(BranchByRegionRequest request) {
        boolean hasDistrictIds = request.getDistrictIds() != null && !request.getDistrictIds().isEmpty();
        boolean hasChiefdomIds = request.getChiefdomIds() != null && !request.getChiefdomIds().isEmpty();
        boolean hasUnionIds = request.getUnionIds() != null && !request.getUnionIds().isEmpty();
        boolean prioritizeUnions = hasDistrictIds && hasChiefdomIds && hasUnionIds;

        Set<Long> combinedChiefdomIds = new HashSet<>();
        if (!prioritizeUnions && hasChiefdomIds) {
            combinedChiefdomIds.addAll(request.getChiefdomIds());
        }
        if (hasUnionIds) {
            combinedChiefdomIds.addAll(resolveChiefdomIdsFromUnions(request.getUnionIds()));
        }
        return combinedChiefdomIds.isEmpty() ? null : new ArrayList<>(combinedChiefdomIds);
    }

    private Set<Long> resolveChiefdomIdsFromUnions(List<Long> unionIds) {
        List<Village> unions = villageRepository.findByIdInAndIsDeletedAndIsActive(unionIds, false, true);
        if (unions == null || unions.isEmpty()) {
            return Set.of();
        }
        return unions.stream()
                .map(Village::getChiefdomId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional
    public void deleteBranch(Long id) {
        if (Objects.isNull(id)) {
            throw new BadRequestException(1003);
        }

        Branch branch = branchRepository.findByIdAndIsDeletedFalse(id);
        if (Objects.isNull(branch)) {
            throw new DataNotFoundException(ErrorCode.BRANCH_NOT_FOUND.getKey(), id.toString());
        }
        geoScopeService.assertDistrictAndChiefdomAccessible(branch.getDistrictId(), branch.getChiefdomId());
        branch.setDeleted(true);
        branch.setActive(false);
        branchRepository.save(branch);
    }

    /** List filters after the caller's scope is applied; {@code noRows} means nothing in scope can match. */
    private record ScopedFilter(List<Long> districtIds, List<Long> chiefdomIds, boolean noRows) {}

    /**
     * Narrows the district or upazila filter to the caller's scope (filters combine with AND in the query).
     * Requested ids outside the scope are dropped; if none remain, or the caller has no access, nothing matches.
     */
    private ScopedFilter applyScope(List<Long> districtIds, List<Long> chiefdomIds) {
        GeoScope scope = geoScopeService.resolveForCurrentUser();
        if (Objects.isNull(scope) || !scope.isGeoScoped()) {
            return new ScopedFilter(districtIds, chiefdomIds, false);
        }
        if (scope.hasNoAccess()) {
            return new ScopedFilter(districtIds, chiefdomIds, true);
        }
        if (scope.getScopeType() == GeoScope.ScopeType.CHIEFDOM) {
            List<Long> scopedChiefdomIds = intersectWithScope(chiefdomIds, scope.getChiefdomIds());
            return new ScopedFilter(districtIds, scopedChiefdomIds, scopedChiefdomIds.isEmpty());
        }
        List<Long> scopedDistrictIds = intersectWithScope(districtIds, scope.getDistrictIds());
        return new ScopedFilter(scopedDistrictIds, chiefdomIds, scopedDistrictIds.isEmpty());
    }

    private static List<Long> intersectWithScope(List<Long> requestedIds, List<Long> scopeIds) {
        if (requestedIds == null || requestedIds.isEmpty()) {
            return new ArrayList<>(scopeIds);
        }
        Set<Long> allowed = new HashSet<>(scopeIds);
        return requestedIds.stream().filter(Objects::nonNull).filter(allowed::contains).distinct().toList();
    }

    private void validateBranchRequest(BranchRequestDTO request) {
        if (StringUtils.isBlank(request.getName())) {
            throw new BadRequestException(1003, "Branch name is required");
        }
        if (StringUtils.isBlank(request.getCode())) {
            throw new BadRequestException(1003, "Branch code is required");
        }
        if (StringUtils.isBlank(request.getCurrentAccountCode())) {
            throw new BadRequestException(1003, "Current account code is required");
        }
        if (Objects.isNull(request.getDistrictId())) {
            throw new BadRequestException(1003, "District is required");
        }
        if (Objects.isNull(request.getChiefdomId())) {
            throw new BadRequestException(1003, "City Corporation/Upazila is required");
        }
    }

    private void normalizeRequest(BranchRequestDTO request) {
        if (request.getName() != null) {
            request.setName(request.getName().trim());
        }
        if (request.getCode() != null) {
            request.setCode(request.getCode().trim());
        }
        if (request.getCurrentAccountCode() != null) {
            request.setCurrentAccountCode(request.getCurrentAccountCode().trim());
        }
    }

    private void setPositionCounts(Branch branch, BranchRequestDTO request) {
        if (request.getSkPositionCount() != null) {
            branch.setSkPositionCount(request.getSkPositionCount());
        }
        if (request.getSsPositionCount() != null) {
            branch.setSsPositionCount(request.getSsPositionCount());
        }
        if (request.getPoPositionCount() != null) {
            branch.setPoPositionCount(request.getPoPositionCount());
        }
        if (request.getFoPositionCount() != null) {
            branch.setFoPositionCount(request.getFoPositionCount());
        }
    }

    private BranchDTO toDto(Branch branch) {
        BranchDTO dto = modelMapper.map(branch, BranchDTO.class);
        dto.setIsActive(branch.isActive());
        if (branch.getDistrictId() != null) {
            districtRepository.findById(branch.getDistrictId()).ifPresent(d -> dto.setDistrictName(d.getName()));
        }
        if (branch.getChiefdomId() != null) {
            chiefdomRepository.findById(branch.getChiefdomId()).ifPresent(c -> dto.setChiefdomName(c.getName()));
        }
        return dto;
    }

    /**
     * Maps Branch to BranchResponseDTO with nested district and chiefdom objects.
     */
    private BranchResponseDTO toResponseDto(Branch branch) {
        BranchResponseDTO dto = modelMapper.map(branch, BranchResponseDTO.class);
        dto.setIsActive(branch.isActive());
        if (branch.getDistrictId() != null) {
            districtRepository.findById(branch.getDistrictId()).ifPresent(d -> dto.setDistrict(mapDistrictToDto(d)));
        }
        if (branch.getChiefdomId() != null) {
            chiefdomRepository.findById(branch.getChiefdomId()).ifPresent(c -> dto.setChiefdom(mapChiefdomToDto(c)));
        }
        return dto;
    }

    private DistrictDTO mapDistrictToDto(District d) {
        DistrictDTO dto = modelMapper.map(d, DistrictDTO.class);
        if (d.getUpdatedAt() != null) {
            dto.setUpdatedAt(d.getUpdatedAt());
        }
        return dto;
    }

    private ChiefdomDTO mapChiefdomToDto(Chiefdom c) {
        ChiefdomDTO dto = modelMapper.map(c, ChiefdomDTO.class);
        if (c.getDistrictId() != null) {
            districtRepository.findById(c.getDistrictId()).ifPresent(d -> dto.setDistrictName(d.getName()));
        }
        return dto;
    }
}

package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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
import com.mdtlabs.coreplatform.adminservice.service.BranchService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.BranchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Branch;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * Implementation of Branch CRUD, list with search/pagination, and listByUser.
 * Branch form uses District and Upazila (chiefdom) only. Validates branch code uniqueness (tenant-scoped).
 */
@Service
public class BranchServiceImpl implements BranchService {

    private final BranchRepository branchRepository;
    private final UserBranchRepository userBranchRepository;
    private final DistrictRepository districtRepository;
    private final ChiefdomRepository chiefdomRepository;
    private final ModelMapper modelMapper;

    public BranchServiceImpl(BranchRepository branchRepository,
                             UserBranchRepository userBranchRepository,
                             DistrictRepository districtRepository,
                             ChiefdomRepository chiefdomRepository,
                             ModelMapper modelMapper) {
        this.branchRepository = branchRepository;
        this.userBranchRepository = userBranchRepository;
        this.districtRepository = districtRepository;
        this.chiefdomRepository = chiefdomRepository;
        this.modelMapper = modelMapper;

        this.modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
    }

    @Override
    @Transactional
    public BranchDTO createBranch(BranchRequestDTO request) {
        if (Objects.isNull(request)) {
            throw new BadRequestException(1003);
        }
        normalizeRequest(request);
        validateBranchRequest(request, null);
        Long tenantId = UserSelectedTenantContextHolder.get();
        if (Objects.isNull(tenantId)) {
            throw new BadRequestException(1001, "Tenant context required");
        }
        if (branchRepository.existsByCodeIgnoreCaseAndTenantIdAndIsDeletedFalse(
                request.getCode().trim(), tenantId)) {
            Logger.logError("Branch code already exists for tenant " + tenantId + " code: " + request.getCode());
            throw new DataConflictException(ErrorCode.BRANCH_CODE_DUPLICATE.getKey(), request.getCode().trim());
        }
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        Branch branch = modelMapper.map(request, Branch.class);
        branch.setTenantId(tenantId);
        branch.setDistrictId(request.getDistrictId());
        branch.setChiefdomId(request.getChiefdomId());
        branch.setActive(request.getIsActive() != null ? request.getIsActive() : true);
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
        validateBranchRequest(request, request.getId());
        Long tenantId = UserSelectedTenantContextHolder.get();
        Branch existing = branchRepository.findByIdAndTenantIdAndIsDeletedFalse(request.getId(), tenantId);
        if (Objects.isNull(existing)) {
            throw new DataNotFoundException(ErrorCode.BRANCH_NOT_FOUND.getKey(), request.getId().toString());
        }
        if (branchRepository.existsByCodeIgnoreCaseAndTenantIdAndIsDeletedFalseAndIdNot(
                request.getCode().trim(), tenantId, request.getId())) {
            Logger.logError("Branch code already exists for tenant " + tenantId + " code: " + request.getCode());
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
    public BranchDTO getBranchById(Long id) {
        if (Objects.isNull(id)) {
            throw new BadRequestException(1003);
        }
        Long tenantId = UserSelectedTenantContextHolder.get();
        Branch branch = branchRepository.findByIdAndTenantIdAndIsDeletedFalse(id, tenantId);
        if (Objects.isNull(branch)) {
            throw new DataNotFoundException(ErrorCode.BRANCH_NOT_FOUND.getKey(), id.toString());
        }
        return toDto(branch);
    }

    @Override
    public ResponseListDTO<BranchResponseDTO> getBranchList(SearchRequestDTO request) {
        ResponseListDTO<BranchResponseDTO> response = new ResponseListDTO<>();
        //allow list without search term
        if (request == null) {
            response.setTotalCount(0L);
            response.setData(new ArrayList<>());
            return response;
        }
        // validate search term only if provided
        if (StringUtils.isNotBlank(request.getSearchTerm()) &&
                !CommonUtil.isValidSearchData(request.getSearchTerm(), Constants.SEARCH_TERM)) {

            response.setTotalCount(0L);
            response.setData(new ArrayList<>());
            return response;
        }
        Long tenantId = request.getTenantId() != null ? request.getTenantId() : UserSelectedTenantContextHolder.get();
        if (Objects.isNull(tenantId)) {
            response.setTotalCount(0L);
            response.setData(new ArrayList<>());
            return response;
        }
        String searchTerm = StringUtils.isNotBlank(request.getSearchTerm()) ? request.getSearchTerm().strip() : null;
        Pageable pageable = null;
        if (request.getLimit() > 0) {
            pageable = Pagination.setPagination(request.getSkip(), request.getLimit(), Constants.UPDATED_AT,
                    Constants.BOOLEAN_FALSE);
        } else {
            pageable = Pageable.unpaged();
        }
        Page<Branch> page = branchRepository.findBranchList(searchTerm, tenantId, pageable);
        if (page != null && !page.isEmpty()) {
            response.setData(page.getContent().stream().map(this::toResponseDto).collect(Collectors.toList()));
            response.setTotalCount(page.getTotalElements());
        }
        return response;
    }

    @Override
    public List<BranchDTO> getBranchesByUser() {
        Long userId = UserContextHolder.getUserDto() != null ? UserContextHolder.getUserDto().getId() : null;
        Long tenantId = UserSelectedTenantContextHolder.get();
        if (Objects.isNull(userId) || Objects.isNull(tenantId)) {
            return new ArrayList<>();
        }
        List<Long> branchIds = userBranchRepository.findBranchIdsByUserIdAndTenantId(userId, tenantId);
        if (branchIds == null || branchIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> set = new HashSet<>(branchIds);
        List<Branch> branches = branchRepository.findByIdInAndTenantIdAndIsDeletedFalseOrderByNameAsc(set, tenantId);
        return branches.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteBranch(Long id) {
        if (Objects.isNull(id)) {
            throw new BadRequestException(1003);
        }
        Long tenantId = UserSelectedTenantContextHolder.get();
        Branch branch = branchRepository.findByIdAndTenantIdAndIsDeletedFalse(id, tenantId);
        if (Objects.isNull(branch)) {
            throw new DataNotFoundException(ErrorCode.BRANCH_NOT_FOUND.getKey(), id.toString());
        }
        branch.setDeleted(true);
        branch.setActive(false);
        branchRepository.save(branch);
    }

    private void validateBranchRequest(BranchRequestDTO request, Long excludeId) {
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

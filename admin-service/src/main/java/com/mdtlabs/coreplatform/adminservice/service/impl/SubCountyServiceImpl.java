package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyRequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.service.SubCountyService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.ErrorConstants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OrganizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

import org.apache.commons.lang3.StringUtils;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * The SubCountyServiceImpl class is a service implementation that handles CRUD related to to SubCounty entity.
 * </p>
 *
 * @author Divya S
 */
@Service
public class SubCountyServiceImpl implements SubCountyService {

    public final SubCountyRepository subCountyRepository;
    public final UserServiceApiInterface userServiceApiInterface;
    public final ModelMapper modelMapper;
    public final HealthFacilityService healthFacilityService;

    public SubCountyServiceImpl(SubCountyRepository subCountyRepository,
                                UserServiceApiInterface userServiceApiInterface,
                                ModelMapper modelMapper, HealthFacilityService healthFacilityService) {
        this.subCountyRepository = subCountyRepository;
        this.userServiceApiInterface = userServiceApiInterface;
        this.modelMapper = modelMapper;
        this.healthFacilityService = healthFacilityService;
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getSubCountyCountByCountyIds(List<Long> countyIds, Boolean isActive) {
        return subCountyRepository.getSubCountyCountByCountyIds(countyIds, isActive);
    }

    /**
     * {@inheritDoc}
     */
    public List<Long> activateOrDeactivateSubCounties(Long countryId, Long accountId, boolean isActive) {
        List<SubCounty> subCounties = subCountyRepository.findByCountryIdAndCountyIdAndIsActive(
                countryId, accountId, !isActive);
        List<Long> tenantIds = new ArrayList<>();
        if (!subCounties.isEmpty()) {
            subCounties.stream().forEach(subcounty -> {
                subcounty.setActive(isActive);
                tenantIds.add(subcounty.getTenantId());
            });
            subCountyRepository.saveAll(subCounties);
        }
        return tenantIds;
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getSubCountyCountByCountryIds(List<Long> countryIds, Boolean isActive) {
        List<Map<String, Object>> subCounties = subCountyRepository.getSubCountyCountByCountryIds(countryIds, isActive);
        if (Objects.nonNull(subCounties)) {
            return subCounties;
        }
        return new ArrayList<>();
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<SubCountyDTO> getAllSubCounties(SearchRequestDTO requestDto) {
        String searchTerm = requestDto.getSearchTerm();
        ResponseListDTO<SubCountyDTO> response = new ResponseListDTO<>();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        searchTerm = !Objects.isNull(searchTerm) ? searchTerm.strip() : null;
        Pageable pageable = null;
        if (0 < requestDto.getLimit()) {
            pageable = Pagination.setPagination(requestDto.getSkip(), requestDto.getLimit(), Constants.UPDATED_AT,
                    Constants.BOOLEAN_FALSE);
        }
        Organization organization = userServiceApiInterface.getOrganizationById(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), requestDto.getTenantId(), CommonUtil.getClient()).getBody();
        if (!Objects.isNull(organization)) {
            Long countryId = organization.getFormName().equals(Constants.COUNTRY) ? organization.getFormDataId() : null;
            Long subCountyId = Objects.isNull(countryId) ? organization.getFormDataId() : null;
            Page<Map<String, Object>> subCounties = subCountyRepository.getSubCounties(
                    searchTerm, countryId, subCountyId, pageable);
            if (!Objects.isNull(subCounties) && !subCounties.isEmpty()) {
                modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
                response.setData(modelMapper.map(subCounties.stream().toList(),
                        new TypeToken<List<SubCountyDTO>>() {}.getType()));
                response.setTotalCount(subCounties.getTotalElements());
            }
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<SubCountyDTO> getSubCountyList(SubCountyRequestDTO requestDto) {
        Logger.logInfo("Fetching sub county List");
        String searchTerm = requestDto.getSearchTerm();
        Pageable pageable = Pagination.setPagination(requestDto.getSkip(), requestDto.getLimit());
        if (StringUtils.isNotEmpty(searchTerm)) {
            searchTerm = searchTerm.replaceAll(Constants.SEARCH_TERM, Constants.EMPTY);
        }
        Organization organization = userServiceApiInterface.getOrganizationById(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), requestDto.getTenantId(), CommonUtil.getClient()).getBody();
        ResponseListDTO<SubCountyDTO> response = new ResponseListDTO<>();
        if (!Objects.isNull(organization)) {
            Long countryId = organization.getFormName().equals(Constants.COUNTRY) ? organization.getFormDataId() : null;
            Long countyId = Objects.isNull(countryId) ? organization.getFormDataId() : null;
            Page<SubCounty> subCounties = subCountyRepository.findSubCounties(
                    searchTerm, countryId, countyId, pageable);
            response.setTotalCount(subCounties.getTotalElements());
            List<SubCountyDTO> subCountyDTOS = new ArrayList<>();
            if (!subCounties.isEmpty()) {
                constructSubCountyListResponse(subCountyDTOS, response, subCounties);
            }
        }
        return response;
    }

    /**
     * <p>
     * Constructs the response object for sub county List.
     * </p>
     *
     * @param subCountyDTOS - sub county DTO list
     * @param response              - response object with sub county list and its count.
     * @param subCounties        - sub counties
     */
    private void constructSubCountyListResponse(List<SubCountyDTO> subCountyDTOS,
                                                ResponseListDTO<SubCountyDTO> response, Page<SubCounty> subCounties) {
        List<Map<String, Object>> noOfHealthFacilities = healthFacilityService.getHealthFacilityCountBySubCountyIds(
                subCounties.stream().map(BaseEntity::getId).toList(), Boolean.TRUE);
        for (SubCounty subCounty : subCounties) {
            SubCountyDTO subCountyDTO = new SubCountyDTO(subCounty.getId(),
                    subCounty.getName(), subCounty.getTenantId());
            noOfHealthFacilities.forEach(healthFacility -> {
                if (subCounty.getId() == healthFacility.get(Constants.SUB_COUNTY_ID)) {
                    subCountyDTO.setHealthFacilityCount(((Long) healthFacility.get(Constants.COUNT)));
                }
            });
            subCountyDTOS.add(subCountyDTO);
        }
        response.setData(subCountyDTOS);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public SubCounty updateSubCounty(SubCounty subCounty) {
        SubCounty existingSubCounty = subCountyRepository
                .findByIdAndIsDeletedFalseAndIsActive(subCounty.getId(), Constants.BOOLEAN_TRUE);

        if (Objects.isNull(existingSubCounty)) {
            Logger.logError(ErrorConstants.SUB_COUNTY_NOT_FOUND + subCounty.getId());
            throw new DataNotFoundException(29010, subCounty.getId().toString());
        }
        if (!Objects.isNull(subCounty.getName())) {
            boolean exists = subCountyRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(
                    subCounty.getName(), subCounty.getId());
            if(exists) {
                Logger.logError(subCounty.getName() + " already exist(s) in the regional database");
                throw new DataConflictException(29011, subCounty.getName());
            }
            existingSubCounty.setName(subCounty.getName());
            Organization organization = new Organization(subCounty.getTenantId(), subCounty.getName());
            userServiceApiInterface.updateOrganization(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                    modelMapper.map(organization, OrganizationDTO.class), CommonUtil.getClient());
        }
        return subCountyRepository.save(existingSubCounty);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public SubCounty createSubCounty(SubCounty subCounty) {
        SubCounty existingSubCounty = subCountyRepository
                .findByNameIgnoreCaseAndIsDeletedFalse(subCounty.getName().strip());
        if (!Objects.isNull(existingSubCounty)) {
            Logger.logError(subCounty.getName() + " already exist(s) in the regional database");
            throw new DataConflictException(29011, subCounty.getName());
        }
        subCounty.setName(subCounty.getName().strip());
        return subCountyRepository.save(subCounty);
    }

    /**
     * {@inheritDoc}
     */
    public SubCountyDTO getSubCountyDetails(SearchRequestDTO requestDto) {
        if (Objects.isNull(requestDto.getId()) || Objects.isNull(requestDto.getTenantId())) {
            Logger.logError("ID and Tenant ID should not be empty.");
            throw new DataNotAcceptableException(20004);
        }
        Map<String, Object> subCounty = subCountyRepository.getSubCountyDetails(requestDto.getId());
        if (subCounty.isEmpty()) {
            Logger.logError(ErrorConstants.SUB_COUNTY_NOT_FOUND + requestDto.getId());
            throw new DataNotFoundException(29010, requestDto.getId().toString());
        }
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        SubCountyDTO subCountyDTO = modelMapper.map(subCounty, SubCountyDTO.class);
        subCountyDTO.setUsers(userServiceApiInterface.getUsersByTenantIds(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDto));
        return subCountyDTO;
    }
}

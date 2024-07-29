package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.transaction.Transactional;

import org.apache.commons.lang3.StringUtils;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyListDTO;
import com.mdtlabs.coreplatform.adminservice.repository.CountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.CountyService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.service.SubCountyService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountyRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OrganizationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * <p>
 * The CountyServiceImpl class is a service implementation that handles CRUD related to to county entity.
 * </p>
 *
 * @author Divya S
 */
@Service
public class CountyServiceImpl implements CountyService {

    public final UserServiceApiInterface userServiceApiInterface;
    public final CountyRepository countyRepository;
    public final ModelMapper modelMapper;
    public final SubCountyService subCountyService;
    public final HealthFacilityService healthFacilityService;
    private final RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;


    public CountyServiceImpl(UserServiceApiInterface userServiceApiInterface,
                             CountyRepository countyRepository, ModelMapper modelMapper,
                             SubCountyService subCountyService, HealthFacilityService healthFacilityService,
                             RedisTemplate<String, Map<Long, List<Long>>> redisTemplate) {
        this.userServiceApiInterface = userServiceApiInterface;
        this.countyRepository = countyRepository;
        this.modelMapper = modelMapper;
        this.subCountyService = subCountyService;
        this.healthFacilityService = healthFacilityService;
        this.redisTemplate = redisTemplate;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<CountyDTO> getCounties(SearchRequestDTO searchRequestDto) {
        Logger.logDebug(("Get county list by passing tenant_id - ").concat(searchRequestDto.getTenantId().toString()));
        String searchTerm = searchRequestDto.getSearchTerm();
        Pageable pageable = null;
        ResponseListDTO<CountyDTO> response = new ResponseListDTO<>();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (0 < searchRequestDto.getLimit()) {
            pageable = Pagination.setPagination(searchRequestDto.getSkip(), searchRequestDto.getLimit(),
                    Constants.UPDATED_AT, Constants.BOOLEAN_FALSE);
        }
        Organization organization = userServiceApiInterface.getOrganizationById(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), searchRequestDto.getTenantId(), CommonUtil.getClient()).getBody();
        if (!Objects.isNull(organization)) {
            Page<County> counties = countyRepository.findCountyList(searchTerm, organization.getFormDataId(),
                    pageable);
            response.setTotalCount(counties.getTotalElements());
            if (!counties.stream().toList().isEmpty()) {
                response.setData(modelMapper.map(counties.stream().toList(), new TypeToken<List<CountyDTO>>() {
                }.getType()));
            }
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<CountyListDTO> getCountyList(SearchRequestDTO searchRequestDTO) {
        Logger.logInfo("Fetch county details with given data");
        Pageable pageable = Pagination.setPagination(searchRequestDTO.getSkip(), searchRequestDTO.getLimit());
        String searchTerm = (!Objects.isNull(searchRequestDTO.getSearchTerm()))
                ? searchRequestDTO.getSearchTerm().replaceAll(Constants.SEARCH_TERM, Constants.EMPTY) : Constants.EMPTY;
        Organization organization = userServiceApiInterface.getOrganizationById(CommonUtil.getAuthToken(),
                UserSelectedTenantContextHolder.get(), searchRequestDTO.getTenantId(), CommonUtil.getClient()).getBody();
        List<CountyListDTO> countyListDtos = new ArrayList<>();
        ResponseListDTO<CountyListDTO> response = new ResponseListDTO<>();
        if (!Objects.isNull(organization)) {
            Page<County> pagedCounties = countyRepository.findCountyList(searchTerm, organization.getFormDataId(),
                    pageable);
            List<County> counties = pagedCounties.stream().toList();

            response.setTotalCount(pagedCounties.getTotalElements());
            constructCountyListResponse(countyListDtos, counties);
        }
        response.setData(countyListDtos);
        return response;
    }

    /**
     * <p>
     * This method is used to construct a response list of county DTOs using the list of counties.
     * </p>
     *
     * @param countyListDtos {@link List<CountyListDTO>} A list of county list DTOs to add
     *                       the constructed county list DTO is given
     * @param counties       {@link List<County>} A list of counties that provide the data like
     *                       ID, tenant ID, name etc., is given
     */
    private void constructCountyListResponse(List<CountyListDTO> countyListDtos, List<County> counties) {
        if (!counties.isEmpty()) {
            List<Long> countyIds = counties.stream().map(BaseEntity::getId).toList();
            List<Map<String, Object>> noOfSubCounties = subCountyService.
                    getSubCountyCountByCountyIds(countyIds, Constants.BOOLEAN_TRUE);
            List<Map<String, Object>> noOfSites = healthFacilityService.getCountByCountyIds(countyIds);
            for (County county : counties) {
                CountyListDTO countyListDto = new CountyListDTO(county.getId(), county.getName(),
                        county.getTenantId());
                noOfSubCounties.forEach(operatingUnit -> {
                    if (county.getId() == operatingUnit.get(Constants.COUNTY_ID)) {
                        countyListDto.setSubCountyCount(((Long) operatingUnit.get(Constants.COUNT)).intValue());
                    }
                });
                noOfSites.forEach(site -> {
                    if (county.getId() == site.get(Constants.COUNTY_ID)) {
                        countyListDto.setHealthFacilityCount(((Long) site.get(Constants.COUNT)).intValue());
                    }
                });
                countyListDtos.add(countyListDto);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public CountyDTO getCountyDetails(SearchRequestDTO searchRequestDTO) {
        if (Objects.isNull(searchRequestDTO.getId()) || Objects.isNull(searchRequestDTO.getTenantId())) {
            Logger.logError("Tenant id  should not be empty or null.");
            throw new DataNotAcceptableException(1005);
        }
        Logger.logDebug(("Getting county information by passing id - ").concat(searchRequestDTO.getId().toString()));
        County county = countyRepository.findByIdAndTenantIdAndIsActiveAndIsDeleted(searchRequestDTO.getId(),
                searchRequestDTO.getTenantId(), true, false);
        if (Objects.isNull(county)) {
            Logger.logError(("No County found for this ID - ").concat(searchRequestDTO.getId().toString()));
            throw new DataNotFoundException(2102);
        }
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        CountyDTO countyDTO = modelMapper.map(county, CountyDTO.class);
        countyDTO.setUsers(userServiceApiInterface.getUsersByTenantIds(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), searchRequestDTO));
        return countyDTO;
    }

    /**
     * {@inheritDoc}
     */
    public County createCounty(CountyRequestDTO countyRequestDTO) {
        Logger.logInfo("Creating county details with given data");
        if (Objects.isNull(countyRequestDTO)) {
            Logger.logError("Request should not be empty.");
            throw new BadRequestException(1003);
        }
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        County county = modelMapper.map(countyRequestDTO, County.class);
        county.setCountryId(countyRequestDTO.getCountryId());
        return countyRepository.save(county);
    }

    /**
     * {@inheritDoc}
     */
    public County updateCounty(CountyRequestDTO countyRequestDTO) {
        Logger.logInfo("Updating county details with given data");
        if (Objects.isNull(countyRequestDTO)) {
            Logger.logError("Request should not be empty.");
            throw new BadRequestException(1003);
        }
        County existingCounty = validateCounty(countyRequestDTO);
        modelMapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        modelMapper.map(countyRequestDTO, existingCounty);
        Organization organization = new Organization();
        organization.setId(countyRequestDTO.getTenantId());
        organization.setName(countyRequestDTO.getName());
        userServiceApiInterface.updateOrganization(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                modelMapper.map(organization, OrganizationDTO.class), CommonUtil.getClient());

        existingCounty.setName(countyRequestDTO.getName());
        return countyRepository.save(existingCounty);
    }

    /**
     * This method is used to validate an county by checking if it exists, if its name is unique,
     * and if its clinical workflows are not empty or null.
     *
     * @param countyRequestDTO {@link CountyRequestDTO} The information about an county and its
     *                         associated workflows is given
     * @return {@link County} The validated county is returned
     */
    private County validateCounty(CountyRequestDTO countyRequestDTO) {
        County existingCounty = countyRepository.findByIdAndIsDeleted(countyRequestDTO.getId(), false);
        if (Objects.isNull(existingCounty)) {
            Logger.logError(("No County found for this ID - ").concat(countyRequestDTO.getId().toString()));
            throw new DataNotFoundException(2102);
        }
        boolean isExist = countyRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(countyRequestDTO.getName(),
                countyRequestDTO.getId());
        if (isExist) {
            Logger.logError(("County with same name already exists - ").concat(countyRequestDTO.getName()));
            throw new DataConflictException(2101, countyRequestDTO.getName().strip());
        }
        return existingCounty;
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public Boolean activateOrDeactivateCounty(CountyRequestDTO countyRequestDTO) {
        String status = Boolean.TRUE.equals(countyRequestDTO.getIsActive()) ? Constants.ACTIVATE : Constants.DEACTIVATE;
        Logger.logDebug(status.concat(" the county org id: ").concat(countyRequestDTO.getTenantId().toString()));
        Boolean isActive = countyRequestDTO.getIsActive();
        County county = countyRepository.findByTenantIdAndIsDeletedFalseAndIsActive(countyRequestDTO.getTenantId(),
                !isActive);
        if (Objects.isNull(county)) {
            Logger.logError("No County found for this ID");
            throw new DataNotFoundException(2102);
        }
        county.setReason(countyRequestDTO.getReason());
        county.setStatus(countyRequestDTO.getStatus());
        county.setActive(isActive);
        county = countyRepository.save(county);
        List<Long> tenantIds = new ArrayList<>();
        tenantIds.addAll(subCountyService.activateOrDeactivateSubCounties(null, county.getId(), isActive));
        List<HealthFacility> healthFacilities = healthFacilityService.activateOrDeactivateHealthFacility(null, county.getId(), null, isActive);
        List<Long> healthFacilitiesTenantIds = new ArrayList<>();
        List<String> healthFacilityFhirIds = new ArrayList<>();
        healthFacilities.forEach(healthFacility -> {
            healthFacilitiesTenantIds.add(healthFacility.getTenantId());
            healthFacilityFhirIds.add(healthFacility.getFhirId());
        });
        tenantIds.addAll(healthFacilitiesTenantIds);
        tenantIds.add(countyRequestDTO.getTenantId());
        userServiceApiInterface.activateOrDeactivateOrg(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                tenantIds, isActive, healthFacilityFhirIds, CommonUtil.getClient());
        userServiceApiInterface.activateOrDeactivateUser(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(),
                tenantIds, isActive, CommonUtil.getClient());
        try {
            redisTemplate.delete(Constants.ORGANIZATION_REDIS_KEY);
        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
        }
        return !Objects.isNull(county);
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public ResponseListDTO<CountyDTO> getDeactivatedCounties(SearchRequestDTO searchRequestDto) {
        Logger.logInfo("Get inactive counties list");
        ResponseListDTO<CountyDTO> response = new ResponseListDTO<>();
        String searchTerm = searchRequestDto.getSearchTerm();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (StringUtils.isNotBlank(searchTerm)) {
            searchTerm = searchTerm.strip();
        }
        Long countryId = null;
        if (!Objects.isNull(searchRequestDto.getTenantId()) && Constants.ZERO != searchRequestDto.getTenantId()) {
            Organization organization = userServiceApiInterface.getOrganizationById(CommonUtil.getAuthToken(),
                    UserSelectedTenantContextHolder.get(), searchRequestDto.getTenantId(), CommonUtil.getClient()).getBody();
            countryId = !Objects.isNull(organization) ? organization.getFormDataId() : null;
        }
        Pageable pageable = Pagination.setPagination(searchRequestDto.getSkip(), searchRequestDto.getLimit(),
                Constants.UPDATED_AT, false);
        Page<County> counties = countyRepository.getDeactivatedCounties(searchTerm, countryId, pageable);
        if (!Objects.isNull(counties) && !counties.isEmpty()) {
            response.setTotalCount(counties.getTotalElements());
            response.setData(modelMapper.map(counties.stream().toList(), new TypeToken<List<CountyDTO>>() {
            }.getType()));
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Map<String, Object>> getCountyCountByCountryIds(List<Long> ids, Boolean isActive) {
        List<Map<String, Object>> counties = countyRepository.getCountyCountByCountryIds(ids, isActive);
        if (Objects.nonNull(counties)) {
            return counties;
        }
        return new ArrayList<>();
    }
}

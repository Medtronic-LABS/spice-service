package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.*;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityFilterDTO;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.util.SuperUserGuard;
import com.mdtlabs.coreplatform.adminservice.service.ClinicalWorkflowService;
import com.mdtlabs.coreplatform.adminservice.service.HealthFacilityService;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.OrganizationUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CommonRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * <p>
 * This service class contain all the business logic for health facility module and
 * perform all the health facility operation here.
 * </p>
 *
 * @author Karthick M created on Dec 30, 2023
 */
@Service
public class HealthFacilityServiceImpl implements HealthFacilityService {

    private final VillageRepository villageRepository;
    private final HealthFacilityRepository healthFacilityRepository;
    private final UserServiceApiInterface userServiceApiInterface;
    private final ClinicalWorkflowService clinicalWorkflowService;
    private final FhirServiceApiInterface fhirServiceApiInterface;
    private final OrganizationUtil organizationUtil;
    public final OrganizationRepository organizationRepository;
    private final ModelMapper modelMapper;
    private final ShasthyaShebikaService shasthyaShebikaService;
    private final SuperUserGuard superUserGuard;
    private final GeoScopeService geoScopeService;

    @Autowired
    public HealthFacilityServiceImpl(VillageRepository villageRepository, HealthFacilityRepository healthFacilityRepository,
                                     UserServiceApiInterface userServiceApiInterface, ClinicalWorkflowService clinicalWorkflowService,
                                     FhirServiceApiInterface fhirServiceApiInterface, OrganizationUtil organizationUtil,
                                     ModelMapper modelMapper, OrganizationRepository organizationRepository,
                                     ShasthyaShebikaService shasthyaShebikaService, SuperUserGuard superUserGuard,GeoScopeService geoScopeService) {
        this.villageRepository = villageRepository;
        this.healthFacilityRepository = healthFacilityRepository;
        this.userServiceApiInterface = userServiceApiInterface;
        this.clinicalWorkflowService = clinicalWorkflowService;
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.organizationUtil = organizationUtil;
        this.organizationRepository = organizationRepository;
        this.modelMapper = modelMapper;
        this.shasthyaShebikaService = shasthyaShebikaService;
        this.superUserGuard = superUserGuard;
        this.geoScopeService = geoScopeService;
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacility createHealthFacility(HealthFacilityRequestDTO request) {
        ModelMapper mapper = new ModelMapper();
        HealthFacility healthFacility = mapper.map(request, HealthFacility.class);
        Long districtId = request.getDistrict() != null ? request.getDistrict().getId() : null;
        Long chiefdomId = request.getChiefdom() != null ? request.getChiefdom().getId() : null;
        geoScopeService.assertDistrictAndChiefdomAccessible(districtId, chiefdomId);
        List<Village> villages = villageRepository.findByIdInAndIsDeletedAndIsActive(request.getLinkedVillageIds(), false, true);
        List<Long> workflowIds = new ArrayList<>();
        workflowIds.addAll(request.getClinicalWorkflowIds());
        if (!Objects.isNull(request.getCustomizedWorkflowIds()) && !request.getCustomizedWorkflowIds().isEmpty()) {
            workflowIds.addAll(request.getCustomizedWorkflowIds());
        }

        List<ClinicalWorkflow> clinicalWorkflows = clinicalWorkflowService.getWorkflowsByIds(workflowIds);
        List<ClinicalWorkflow> healthFacilityclinicalWorkflows = clinicalWorkflows.stream()
                .filter(workflow -> workflow.getModuleType().equals(Constants.CLINICAL))
                .collect(Collectors.toCollection(ArrayList::new));
        if (!Objects.isNull(request.getCustomizedWorkflowIds()) && !request.getCustomizedWorkflowIds().isEmpty()) {
            List<ClinicalWorkflow> healthFacilitycustomizedWorkflows = clinicalWorkflows.stream()
                    .filter(workflow -> workflow.getModuleType().equals(Constants.CUSTOMIZED))
                    .collect(Collectors.toCollection(ArrayList::new));
            healthFacility.setCustomizedWorkflows(healthFacilitycustomizedWorkflows);
        }
        healthFacility.setClinicalWorkflows(healthFacilityclinicalWorkflows);
        healthFacility.setLinkedVillages(villages);
        healthFacilityRepository.save(healthFacility);
        return healthFacility;
    }

    @Override
    public void verifyHealthFacility(HealthFacilityRequestDTO request) {
        if (CommonUtil.isCommunityApp(request.getAppTypes())) {
            List<HealthFacility> healthFacilities = healthFacilityRepository.findByCodeAndCountryIdAndIsDeletedFalseAndIsActiveTrue(request.getPostalCode(), request.getCountry().getId());
            if (!Objects.isNull(healthFacilities) && !healthFacilities.isEmpty()) {
                throw new DataConflictException(1015, healthFacilities.getFirst().getName());
            }
        } else {
            HealthFacility healthFacility = healthFacilityRepository.findByNameIgnoreCaseAndIsDeletedAndIsActive(request.getName(),
                    false, true);
            if (!Objects.isNull(healthFacility)) {
                throw new DataConflictException(1016, request.getName());
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public UserResponseDTO addHealthFacilityUser(UserRequestDTO request) {
        return userServiceApiInterface.addAdmin(CommonUtil.getAuthToken(),
                CommonUtil.getAuthCookie(), UserContextHolder.getUserDto().getClient(), request).getBody();
    }

    /**
     * {@inheritDoc}
     */
    public UserResponseDTO updateHealthFacilityUser(UserRequestDTO request) {
        return userServiceApiInterface.updateAdmin(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), UserContextHolder.getUserDto().getClient(),
                request).getBody();
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacilityDTO getHealthFacilityDetails(SearchRequestDTO request) {
        if (Objects.isNull(request.getId()) || Objects.isNull(request.getTenantId())) {
            throw new BadRequestException(20004);
        }
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeleted(request.getId(), request.getTenantId(), false);
        if (Objects.isNull(healthFacility)) {
            throw new DataNotFoundException(27007);
        }
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        SearchRequestDTO requestDTO = new SearchRequestDTO();
        requestDTO.setAppTypes(request.getAppTypes());
        requestDTO.setTenantIds(List.of(request.getTenantId()));
        List<UserResponseDTO> linkedPeerUsers = userServiceApiInterface.getPeerSupervisors(CommonUtil.getAuthToken(),
                CommonUtil.getAuthCookie(), UserContextHolder.getUserDto().getClient(), requestDTO).getBody();
        HealthFacilityDTO healthFacilityDTO = new ModelMapper().map(healthFacility, HealthFacilityDTO.class);
        healthFacilityDTO.setPeerSupervisors(linkedPeerUsers);
        return healthFacilityDTO;
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacility updateHealthFacility(HealthFacilityRequestDTO request) {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                request.getId(), request.getTenantId(), false, true);
        if (Objects.isNull(healthFacility)) {
            throw new DataNotFoundException(27007);
        }
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        mapper.map(request, healthFacility);
        assertUpdatedDistrictAndChiefdomAccessible(request, healthFacility);
        validateRemovedLinkedVillages(healthFacility, request.getLinkedVillageIds(), request.getTenantId());
        applyLinkedVillagesToHealthFacility(request, healthFacility);
        applyWorkflowsToHealthFacility(request, healthFacility);
        userServiceApiInterface.updateHealthFacilityOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                CommonUtil.getClient(), request);
        request.setFhirId(healthFacility.getFhirId());
        fhirServiceApiInterface.updateOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(), request);

        return healthFacilityRepository.save(healthFacility);
    }

    private void assertUpdatedDistrictAndChiefdomAccessible(HealthFacilityRequestDTO request, HealthFacility healthFacility) {
        if (request.getDistrict() == null && request.getChiefdom() == null) {
            return;
        }
        geoScopeService.assertDistrictAndChiefdomAccessible(
                resolveDistrictIdForUpdate(request, healthFacility),
                resolveChiefdomIdForUpdate(request, healthFacility));
    }

    private Long resolveDistrictIdForUpdate(HealthFacilityRequestDTO request, HealthFacility healthFacility) {
        if (request.getDistrict() != null) {
            return request.getDistrict().getId();
        }
        return healthFacility.getDistrict() != null ? healthFacility.getDistrict().getId() : null;
    }

    private Long resolveChiefdomIdForUpdate(HealthFacilityRequestDTO request, HealthFacility healthFacility) {
        if (request.getChiefdom() != null) {
            return request.getChiefdom().getId();
        }
        return healthFacility.getChiefdom() != null ? healthFacility.getChiefdom().getId() : null;
    }

    private void applyLinkedVillagesToHealthFacility(HealthFacilityRequestDTO request, HealthFacility healthFacility) {
        if (Objects.isNull(request.getLinkedVillageIds()) || request.getLinkedVillageIds().isEmpty()) {
            return;
        }
        List<Village> villages = villageRepository.findByIdInAndIsDeletedAndIsActive(
                request.getLinkedVillageIds(), false, true);
        healthFacility.setLinkedVillages(villages);
    }

    private void validateRemovedLinkedVillages(HealthFacility healthFacility, List<Long> proposedLinkedVillageIds,
            Long tenantId) {
        if (Objects.isNull(proposedLinkedVillageIds)
                || Objects.isNull(healthFacility.getLinkedVillages())
                || healthFacility.getLinkedVillages().isEmpty()) {
            return;
        }
        Set<Long> proposedIds = new HashSet<>(proposedLinkedVillageIds);
        List<Long> removedVillageIds = healthFacility.getLinkedVillages().stream()
                .map(BaseEntity::getId)
                .filter(id -> !proposedIds.contains(id))
                .toList();
        assertLinkedUnionsNotInUse(removedVillageIds, tenantId);
    }

    private void assertLinkedUnionsNotInUse(List<Long> removedVillageIds, Long tenantId) {
        if (removedVillageIds.isEmpty()) {
            return;
        }
        if (villageRepository.existsUserLinkedVillagesInTenant(removedVillageIds, tenantId)
                || villageRepository.existsSsSubVillageAssignmentsForVillagesInTenant(removedVillageIds, tenantId)) {
            throw new BadRequestException(27014);
        }
    }

    private void applyWorkflowsToHealthFacility(HealthFacilityRequestDTO request, HealthFacility healthFacility) {
        if (Objects.isNull(request.getClinicalWorkflowIds()) || request.getClinicalWorkflowIds().isEmpty()) {
            return;
        }
        List<Long> workflowIds = new ArrayList<>(request.getClinicalWorkflowIds());
        if (!Objects.isNull(request.getCustomizedWorkflowIds()) && !request.getCustomizedWorkflowIds().isEmpty()) {
            workflowIds.addAll(request.getCustomizedWorkflowIds());
        }
        List<ClinicalWorkflow> clinicalWorkflows = clinicalWorkflowService.getWorkflowsByIds(workflowIds);
        healthFacility.setClinicalWorkflows(clinicalWorkflows.stream()
                .filter(workflow -> Constants.CLINICAL.equals(workflow.getModuleType()))
                .collect(Collectors.toCollection(ArrayList::new)));
        List<ClinicalWorkflow> customizedWorkflows = clinicalWorkflows.stream()
                .filter(workflow -> Constants.CUSTOMIZED.equals(workflow.getModuleType()))
                .collect(Collectors.toCollection(ArrayList::new));
        if (!customizedWorkflows.isEmpty()) {
            healthFacility.setCustomizedWorkflows(customizedWorkflows);
        }
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<HealthFacilityDTO> getHealthFacilities(SearchRequestDTO request) {
        ResponseListDTO<HealthFacilityDTO> response = new ResponseListDTO<>();
        if (!CommonUtil.isValidSearchData(request.getSearchTerm(), Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (geoScopeService.isGeoScopedWithNoAccess()) {
            response.setTotalCount(0L);
            return response;
        }
        geoScopeService.applyHealthFacilityListScope(request);
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        Page<HealthFacility> healthFacilities = getHealthFacilitiesPage(request);

        if (!Objects.isNull(healthFacilities) && !healthFacilities.isEmpty()) {
            response.setData(modelMapper.map(healthFacilities.toList(), new TypeToken<List<HealthFacilityDTO>>() {
            }.getType()));
            response.setTotalCount(healthFacilities.getTotalElements());
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<HealthFacilityListDTO> getHealthFacilityListView(SearchRequestDTO request) {
        ResponseListDTO<HealthFacilityListDTO> response = new ResponseListDTO<>();
        if (!CommonUtil.isValidSearchData(request.getSearchTerm(), Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (geoScopeService.isGeoScopedWithNoAccess()) {
            response.setTotalCount(0L);
            return response;
        }
        geoScopeService.applyHealthFacilityListScope(request);
        Page<HealthFacilityListDTO> healthFacilities = getHealthFacilityListViewPage(request);

        if (!Objects.isNull(healthFacilities) && !healthFacilities.isEmpty()) {
            response.setData(healthFacilities.toList());
            response.setTotalCount(healthFacilities.getTotalElements());
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public UserResponseDTO deleteHealthFacilityAdmin(SearchRequestDTO request) {
        superUserGuard.assertNotSuperUserTarget(request.getId());
        List<HealthFacility> healthFacilities = null;
        if (!Objects.isNull(request.getTenantIds()) && !request.getTenantIds().isEmpty()) {
            healthFacilities = healthFacilityRepository.findByTenantIdInAndIsDeleted(
                request.getTenantIds(), Boolean.FALSE);
                request.setHealthFacilityLinkedVillages(healthFacilities.stream()
                        .flatMap(facility -> facility.getLinkedVillages().stream().map(BaseEntity::getId))
                        .toList());
        }
        return userServiceApiInterface.removeAdmin(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
            UserContextHolder.getUserDto().getClient(), request).getBody();
    }

    /**
     * {@inheritDoc}
     */
    public UserResponseDTO deactivateHealthFacilityAdmin(SearchRequestDTO request) {
        superUserGuard.assertNotSuperUserTarget(request.getId());
        return userServiceApiInterface.deactivateAdmin(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(), request).getBody();
    }

    /**
     * {@inheritDoc}
     */
    public UserResponseDTO activateHealthFacilityAdmin(UserRequestDTO request) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findAllHealthFAcilityByUserId(request.getId());
        if (healthFacilities.size() == 1 && (healthFacilities.stream().anyMatch(healthFacility -> !healthFacility.isActive()))) {
               throw new DataConflictException(27013);
        }
        return userServiceApiInterface.activateAdmin(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(), request).getBody();
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getHealthFacilitiesByCountryId(Long countryId) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findByCountryIdAndIsDeleted(countryId, false);
        return new ModelMapper().map(healthFacilities, new TypeToken<List<HealthFacilityDTO>>() {
            }.getType());
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getHealthFacilitiesByTenants(List<Long> tenantIds) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findByTenantIdInAndIsDeleted(tenantIds, false);
        return new ModelMapper().map(healthFacilities, new TypeToken<List<HealthFacilityDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getHealthFacilitiesByChiefdomId(Long chiefdomId) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findByChiefdomIdAndIsDeletedAndIsActive(chiefdomId, false, true);
        return new ModelMapper().map(healthFacilities, new TypeToken<List<HealthFacilityDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getHealthFacilitiesByChiefdomIds(List<Long> chiefdomIds) {
        return getHealthFacilitiesByIds(chiefdomIds,
                ids -> healthFacilityRepository.findByChiefdomIdInAndIsDeletedAndIsActive(ids, false, true));
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getHealthFacilitiesByDistrictIds(List<Long> districtIds) {
        return getHealthFacilitiesByIds(districtIds,
                ids -> healthFacilityRepository.findByDistrictIdInAndIsDeletedAndIsActive(ids, false, true));
    }

    /**
     * {@inheritDoc}
     */
    public List<VillageDTO> getVillagesByFacility(List<Long> tenantIds) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findByTenantIdInAndIsDeleted(tenantIds, false);
        Set<Village> villages = new HashSet<>();
        if (!Objects.isNull(healthFacilities)) {
            healthFacilities.stream().forEach(healthFacilitity -> {
                villages.addAll(healthFacilitity.getLinkedVillages());
            });
        }
        return new ModelMapper().map(villages, new TypeToken<List<VillageDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacilityRequestDTO getHealthFacilityByFhirId(RequestDTO requestDTO) {
        HealthFacility healthFacility = healthFacilityRepository.findByFhirIdAndIsDeletedFalseAndIsActiveTrue(requestDTO.getFhirId());
        if (Objects.isNull(healthFacility)) {
            throw new DataNotFoundException(27007);
        }
        return new ModelMapper().map(healthFacility, HealthFacilityRequestDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getAllHealthFacilities() {
        return mapHealthFacilityToDTO(healthFacilityRepository.findAllByIsDeletedFalseAndIsActiveTrue());
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacilityDTO> getAllHealthFacilitiesByDistrictId(SearchRequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getDistrictId())) {
            throw new DataNotFoundException(1010);
        }
        return mapHealthFacilityToDTO(healthFacilityRepository.findAllByDistrictIdAndIsDeletedFalseAndIsActiveTrue(
                requestDTO.getDistrictId()));
    }

    /**
     * Converts a list of {@link HealthFacility} entities into a list of {@link HealthFacilityDTO} objects.
     * <p>
     * This method iterates over each {@link HealthFacility} in the provided list, creating a new {@link HealthFacilityDTO}
     * for each, and populating it with the corresponding properties from the {@link HealthFacility} entity. The resulting
     * list of {@link HealthFacilityDTO}s is then returned. This is useful for converting database entities into a form
     * that can be easily transferred over the network or processed by the front-end.
     * </p>
     *
     * @param healthFacilities A list of {@link HealthFacility} entities to be converted.
     * @return A list of {@link HealthFacilityDTO}s corresponding to the input list of {@link HealthFacility} entities.
     */
    private List<HealthFacilityDTO> mapHealthFacilityToDTO(List<HealthFacility> healthFacilities) {
        List<HealthFacilityDTO> healthFacilityDTOS = new ArrayList<>();
        for (HealthFacility healthFacility : healthFacilities) {
            HealthFacilityDTO healthFacilityDTO = new HealthFacilityDTO();
            healthFacilityDTO.setId(healthFacility.getId());
            healthFacilityDTO.setName(healthFacility.getName());
            healthFacilityDTO.setTenantId(healthFacility.getTenantId());
            healthFacilityDTO.setFhirId(healthFacility.getFhirId());
            healthFacilityDTOS.add(healthFacilityDTO);
        }
        return healthFacilityDTOS;
    }

    private List<HealthFacilityDTO> getHealthFacilitiesByIds(List<Long> ids,
            Function<List<Long>, List<HealthFacility>> facilityFetcher) {
        List<Long> distinctIds = getDistinctIds(ids);
        if (distinctIds.isEmpty()) {
            return new ArrayList<>();
        }
        return new ModelMapper().map(facilityFetcher.apply(distinctIds), new TypeToken<List<HealthFacilityDTO>>() {
        }.getType());
    }

    private List<Long> getDistinctIds(List<Long> ids) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String deleteHealthFacility(SearchRequestDTO request) {
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(request.getId(), request.getTenantId(), false, true);
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        healthFacility.setActive(false);
        healthFacility.setDeleted(true);
        healthFacilityRepository.save(healthFacility);
        return healthFacility.getFhirId();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deactivateHealthFacility(SearchRequestDTO request) {
        userServiceApiInterface.deactivateHealthFacilityUser(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(), request);
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(request.getId(), request.getTenantId(), false, true);
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        shasthyaShebikaService.clearSubVillageAssignmentsByTenantId(healthFacility.getTenantId());
        healthFacility.setActive(Boolean.FALSE);
        healthFacility.getLinkedVillages().clear();
        Organization organization = organizationRepository.findByIdAndIsDeletedFalse(healthFacility.getTenantId());
        organization.setActive(Boolean.FALSE);
        healthFacilityRepository.save(healthFacility);
    }

    /**
     * {@inheritDoc}
     */
    public void validateHealthFacility(SearchRequestDTO request) {
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(request.getHealthFacilityId(),
                request.getTenantId(), false, true);
        if (Objects.isNull(healthFacility)) {
            throw new DataNotFoundException(27007);
        }
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        List<Long> removedVillageIds = new ArrayList<>(
                healthFacility.getLinkedVillages().stream().map(BaseEntity::getId).toList());
        removedVillageIds.removeAll(request.getLinkedVillageIds());
        assertLinkedUnionsNotInUse(removedVillageIds, request.getTenantId());
        userServiceApiInterface.validatePeerSupervisors(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), CommonUtil.getClient(),request);
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getCountByDistrictIds(List<Long> countyIds) {
        return healthFacilityRepository.getCountByDistrictIds(countyIds);
    }

    /**
     * {@inheritDoc}
     */
    public List<Long> getFacilityVillageIdsByTenantId() {
        HealthFacility healthFacility = healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(UserSelectedTenantContextHolder.get());
        if (Objects.isNull(healthFacility)) {
            throw new DataNotFoundException(27007);
        }
        return Objects.isNull(healthFacility.getLinkedVillages()) || healthFacility.getLinkedVillages().isEmpty() ? new ArrayList<>() :
            healthFacility.getLinkedVillages().stream().map(BaseEntity::getId).toList();
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getHealthFacilityCountByCountryIds(List<Long> list, Boolean booleanTrue) {
        return healthFacilityRepository.getHealthFacilityCountByCountryIds(list, booleanTrue);
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacility> activateOrDeactivateHealthFacility(Long countryId, Long districtId, Long chiefdomId,
                                                boolean isActive) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findHealthFacilityDistrict(countryId, districtId, chiefdomId, !isActive);
        if (!healthFacilities.isEmpty()) {
            healthFacilities.stream().forEach(healthFacility -> {
                healthFacility.setActive(isActive);
            });
            healthFacilityRepository.saveAll(healthFacilities);
        }
        return healthFacilities;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void activateHealthFacility(SearchRequestDTO request) {
        userServiceApiInterface.activateHealthFacilityUser(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(), request);
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(request.getId(), request.getTenantId(), false, false);
        geoScopeService.assertHealthFacilityAccessible(healthFacility);

        if (!request.getLinkedVillageIds().isEmpty()) {
            List<Village> villages = villageRepository.findAllById(request.getLinkedVillageIds());
            healthFacility.setLinkedVillages(villages);
        }

        healthFacility.setActive(Boolean.TRUE);
        Organization organization = organizationRepository.findByIdAndIsDeletedFalse(healthFacility.getTenantId());
        organization.setActive(Boolean.TRUE);
        healthFacilityRepository.save(healthFacility);
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<HealthFacilityFilterDTO> getHealthFacilitiesFilter(SearchRequestDTO request) {
        ResponseListDTO<HealthFacilityFilterDTO> response = new ResponseListDTO<>();
        if (!CommonUtil.isValidSearchData(request.getSearchTerm(), Constants.SEARCH_TERM)) {
            response.setTotalCount(0L);
            return response;
        }
        if (geoScopeService.isGeoScopedWithNoAccess()) {
            response.setTotalCount(0L);
            return response;
        }
        geoScopeService.applyHealthFacilityListScope(request);
        Page<HealthFacility> healthFacilities = getHealthFacilitiesPage(request);

        if (!Objects.isNull(healthFacilities) && !healthFacilities.isEmpty()) {
            response.setData(new ModelMapper().map(healthFacilities.stream().toList(), new TypeToken<List<HealthFacilityFilterDTO>>() {
            }.getType()));
            response.setTotalCount(healthFacilities.getTotalElements());
        }
        return response;
    }

    private Page<HealthFacility> getHealthFacilitiesPage(SearchRequestDTO request) {
        Pageable pageable = resolvePageable(request);
        Set<Long> tenantIds = resolveTenantIds(request);

        return tenantIds.isEmpty() ? healthFacilityRepository.getHealthFacilitiesWithOutTenants(request.getSearchTerm(), request.getCountryId(),
                pageable, getListOrNull(request.getHealthFacilityTypes()),
                getListOrNull(request.getDistrictIds()), getListOrNull(request.getChiefdomIds()), request.isIncludesDisabled()) : healthFacilityRepository.getHealthFacilities(request.getSearchTerm(), request.getCountryId(),
                tenantIds, pageable, getListOrNull(request.getHealthFacilityTypes()),
                getListOrNull(request.getDistrictIds()), getListOrNull(request.getChiefdomIds()), request.isIncludesDisabled());
    }

    /**
     * Slim grid projection of {@link #getHealthFacilitiesPage}, selecting only the fields the
     * health facility list grid displays via {@link HealthFacilityRepository#getHealthFacilityListView}.
     */
    private Page<HealthFacilityListDTO> getHealthFacilityListViewPage(SearchRequestDTO request) {
        Pageable pageable = resolvePageable(request);
        Set<Long> tenantIds = resolveTenantIds(request);

        return tenantIds.isEmpty() ? healthFacilityRepository.getHealthFacilityListViewWithoutTenants(request.getSearchTerm(), request.getCountryId(),
                pageable, getListOrNull(request.getHealthFacilityTypes()),
                getListOrNull(request.getDistrictIds()), getListOrNull(request.getChiefdomIds()), request.isIncludesDisabled()) : healthFacilityRepository.getHealthFacilityListView(request.getSearchTerm(), request.getCountryId(),
                tenantIds, pageable, getListOrNull(request.getHealthFacilityTypes()),
                getListOrNull(request.getDistrictIds()), getListOrNull(request.getChiefdomIds()), request.isIncludesDisabled());
    }

    private Pageable resolvePageable(SearchRequestDTO request) {
        return 0 < request.getLimit() ? Pagination.setPagination(request.getSkip(), request.getLimit(), Constants.UPDATED_AT,
                Constants.BOOLEAN_FALSE) : null;
    }

    private Set<Long> resolveTenantIds(SearchRequestDTO request) {
        Set<Long> tenantIds = new HashSet<>();

        if (Objects.nonNull(request.getTenantId())) {
            tenantIds.addAll(organizationUtil.getParentChildTenantMap().get(request.getTenantId()));
        } else if (Objects.nonNull(request.getTenantIds())) {
            for (Long tenantId : request.getTenantIds()) {
                List<Long> ids = organizationUtil.getParentChildTenantMap().get(tenantId);
                if (Objects.nonNull(ids)) {
                    tenantIds.addAll(organizationUtil.getParentChildTenantMap().get(tenantId));
                }
            }
        }
        return tenantIds;
    }

    /**
     * <p>
     *     Helper method to convert empty lists to null
     * </p>
     *
     * @param list - List to validate.
     * @return -  Returns validated list or null.
     * @param <T> - List type to validate
     */
    private <T> List<T> getListOrNull(List<T> list) {
        return Objects.isNull(list) || list.isEmpty() ? null : list;
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getHealthFacilityCountByChiefdomIds(List<Long> chiefdomIds, boolean isActive) {
        return healthFacilityRepository.getHealthFacilityCountByChiefdomIds(chiefdomIds, isActive);
    }
    
    /**
     * {@inheritDoc}
     */
    public Set<HealthFacility> getHealthFacilitiesByIds(Set<Long> ids) {
        return healthFacilityRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true);
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacility getHealthFacilityByTenantId(Long tenantId) {
        return healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(tenantId);
    }

    /**
     * {@inheritDoc}
     */
    public HealthFacility getHealthFacilityById(Long id) {
        if (Objects.isNull(id) || Constants.LONG_ZERO.equals(id)) {
            throw new BadRequestException(1002);
        }
        return healthFacilityRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id);
    }

    /**
     * @{inheritDoc}
     */
    @Override
    public List<HealthFacilityDTO> getDistrictHealthFacilitiesByTenantId(Long tenantId) {
        List<HealthFacility> healthFacilities = healthFacilityRepository.findDistrictFacilitiesByTenantId(tenantId);
        return healthFacilities.stream().map(
                healthFacility -> modelMapper.map(healthFacility, HealthFacilityDTO.class)).toList();
    }

    /**
     * {@inheritDoc}
     */
    public List<HealthFacility> getHealthFacilityByCountry(CommonRequestDTO requestDTO) {
        List<HealthFacility> sites = null;
        sites = healthFacilityRepository.getHealthFacilityByCountryAndTenant(requestDTO.getSearchTerm(), requestDTO.getTenantId(),
                requestDTO.getCountryId());
        return Objects.isNull(sites) ? new ArrayList<>() : sites;
    }

    /**
     * {@inheritDoc}
     */
    public List<String> getAllHealthFacilityIds() {
        return healthFacilityRepository.getAllHealthFacilityIds();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isPostalCodeUnique(String postalCode, Long excludeTenantId) {
        if (postalCode == null || postalCode.isBlank()) {
            return true;
        }
        HealthFacility existing = healthFacilityRepository.findFirstByPostalCodeIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(postalCode.trim());
        if (existing == null) {
            return true;
        }
        return excludeTenantId != null && Objects.equals(existing.getTenantId(), excludeTenantId);
    }

}

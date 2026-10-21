package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Objects;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.util.HealthFacilityInitializer;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;

/**
 * <p>
 * Holds the database-only parts of the health facility flows that also call remote services.
 * Each method is a short transaction on its own bean, so {@link HealthFacilityServiceImpl} can call the
 * remote services outside of any transaction (no connection is held across a network call) and the
 * proxy-based transaction is not bypassed by a self-invocation.
 * </p>
 */
@Service
public class HealthFacilityTransactionalService {

    private final HealthFacilityRepository healthFacilityRepository;
    private final OrganizationRepository organizationRepository;
    private final VillageRepository villageRepository;
    private final ShasthyaShebikaService shasthyaShebikaService;
    private final GeoScopeService geoScopeService;

    public HealthFacilityTransactionalService(HealthFacilityRepository healthFacilityRepository,
                                              OrganizationRepository organizationRepository,
                                              VillageRepository villageRepository,
                                              ShasthyaShebikaService shasthyaShebikaService,
                                              GeoScopeService geoScopeService) {
        this.healthFacilityRepository = healthFacilityRepository;
        this.organizationRepository = organizationRepository;
        this.villageRepository = villageRepository;
        this.shasthyaShebikaService = shasthyaShebikaService;
        this.geoScopeService = geoScopeService;
    }

    /**
     * Fetches a health facility and maps it to {@link HealthFacilityDTO} while the persistence context is open,
     * so the lazy associations are read inside the transaction.
     *
     * @param request the request carrying the id and tenant id of the health facility
     * @return {@link HealthFacilityDTO} the mapped health facility
     */
    @Transactional(readOnly = true)
    public HealthFacilityDTO getHealthFacilityDetails(SearchRequestDTO request) {
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeleted(request.getId(),
                request.getTenantId(), false);
        if (Objects.isNull(healthFacility)) {
            throw new DataNotFoundException(27007);
        }
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        HealthFacilityInitializer.initializeCulture(List.of(healthFacility));
        return new ModelMapper().map(healthFacility, HealthFacilityDTO.class);
    }

    /**
     * Deactivates a health facility and its organization, clears its linked villages and sub village
     * assignments in a single transaction.
     *
     * @param request the request carrying the id and tenant id of the health facility
     */
    @Transactional
    public void deactivateHealthFacility(SearchRequestDTO request) {
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                request.getId(), request.getTenantId(), false, true);
        geoScopeService.assertHealthFacilityAccessible(healthFacility);
        shasthyaShebikaService.clearSubVillageAssignmentsByTenantId(healthFacility.getTenantId());
        healthFacility.setActive(Boolean.FALSE);
        healthFacility.getLinkedVillages().clear();
        Organization organization = organizationRepository.findByIdAndIsDeletedFalse(healthFacility.getTenantId());
        organization.setActive(Boolean.FALSE);
        organizationRepository.save(organization);
        healthFacilityRepository.save(healthFacility);
    }

    /**
     * Activates a health facility and its organization and relinks the given villages in a single transaction.
     *
     * @param request the request carrying the id, tenant id and linked village ids of the health facility
     */
    @Transactional
    public void activateHealthFacility(SearchRequestDTO request) {
        HealthFacility healthFacility = healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                request.getId(), request.getTenantId(), false, false);
        geoScopeService.assertHealthFacilityAccessible(healthFacility);

        if (!request.getLinkedVillageIds().isEmpty()) {
            List<Village> villages = villageRepository.findAllById(request.getLinkedVillageIds());
            healthFacility.setLinkedVillages(villages);
        }

        healthFacility.setActive(Boolean.TRUE);
        Organization organization = organizationRepository.findByIdAndIsDeletedFalse(healthFacility.getTenantId());
        organization.setActive(Boolean.TRUE);
        organizationRepository.save(organization);
        healthFacilityRepository.save(healthFacility);
    }
}

package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;

@ExtendWith(MockitoExtension.class)
class HealthFacilityTransactionalServiceTest {

    private static final Long ID = 1L;
    private static final Long TENANT_ID = 11L;

    @InjectMocks
    private HealthFacilityTransactionalService service;

    @Mock
    private HealthFacilityRepository healthFacilityRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private ShasthyaShebikaService shasthyaShebikaService;

    @Mock
    private GeoScopeService geoScopeService;

    private SearchRequestDTO request() {
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(ID);
        request.setTenantId(TENANT_ID);
        return request;
    }

    private HealthFacility facility(boolean active) {
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setId(ID);
        healthFacility.setTenantId(TENANT_ID);
        healthFacility.setActive(active);
        healthFacility.setLinkedVillages(new ArrayList<>(List.of(new Village())));
        return healthFacility;
    }

    private Organization organization(boolean active) {
        Organization organization = new Organization();
        organization.setId(TENANT_ID);
        organization.setActive(active);
        return organization;
    }

    @Test
    void deactivateSavesFacilityAndOrganizationAndClearsVillages() {
        HealthFacility healthFacility = facility(true);
        Organization organization = organization(true);
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(ID, TENANT_ID, false, true))
                .thenReturn(healthFacility);
        when(organizationRepository.findByIdAndIsDeletedFalse(TENANT_ID)).thenReturn(organization);

        service.deactivateHealthFacility(request());

        verify(geoScopeService).assertHealthFacilityAccessible(healthFacility);
        verify(shasthyaShebikaService).clearSubVillageAssignmentsByTenantId(TENANT_ID);
        verify(organizationRepository).save(organization);
        verify(healthFacilityRepository).save(healthFacility);
        assertFalse(organization.isActive());
        assertFalse(healthFacility.isActive());
        assertTrue(healthFacility.getLinkedVillages().isEmpty());
    }

    @Test
    void activateSavesFacilityAndOrganizationAndRelinksVillages() {
        HealthFacility healthFacility = facility(false);
        Organization organization = organization(false);
        SearchRequestDTO request = request();
        request.setLinkedVillageIds(List.of(5L));
        List<Village> villages = List.of(new Village());
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(ID, TENANT_ID, false, false))
                .thenReturn(healthFacility);
        when(villageRepository.findAllById(List.of(5L))).thenReturn(villages);
        when(organizationRepository.findByIdAndIsDeletedFalse(TENANT_ID)).thenReturn(organization);

        service.activateHealthFacility(request);

        verify(organizationRepository).save(organization);
        verify(healthFacilityRepository).save(healthFacility);
        assertTrue(organization.isActive());
        assertTrue(healthFacility.isActive());
        assertEquals(villages, healthFacility.getLinkedVillages());
    }

    @Test
    void activateKeepsVillagesWhenNoneAreGiven() {
        HealthFacility healthFacility = facility(false);
        SearchRequestDTO request = request();
        request.setLinkedVillageIds(new ArrayList<>());
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(ID, TENANT_ID, false, false))
                .thenReturn(healthFacility);
        when(organizationRepository.findByIdAndIsDeletedFalse(TENANT_ID)).thenReturn(organization(false));

        service.activateHealthFacility(request);

        verify(villageRepository, never()).findAllById(org.mockito.ArgumentMatchers.any());
        assertEquals(1, healthFacility.getLinkedVillages().size());
    }

    @Test
    void detailsThrowsWhenFacilityIsMissing() {
        SearchRequestDTO detailsRequest = request();

        assertThrows(DataNotFoundException.class, () -> service.getHealthFacilityDetails(detailsRequest));
    }

    @Test
    void detailsMapsFacilityAfterTheAccessCheck() {
        HealthFacility healthFacility = facility(true);
        healthFacility.setName("facility");
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeleted(ID, TENANT_ID, false)).thenReturn(healthFacility);

        HealthFacilityDTO dto = service.getHealthFacilityDetails(request());

        verify(geoScopeService).assertHealthFacilityAccessible(healthFacility);
        assertEquals("facility", dto.getName());
        assertEquals(1, dto.getLinkedVillages().size());
    }

    @Test
    void writesAreTransactionalAndTheReadIsReadOnly() throws NoSuchMethodException {
        assertFalse(transactional("deactivateHealthFacility").readOnly());
        assertFalse(transactional("activateHealthFacility").readOnly());
        assertTrue(transactional("getHealthFacilityDetails").readOnly());
    }

    private Transactional transactional(String name) throws NoSuchMethodException {
        Method method = HealthFacilityTransactionalService.class.getMethod(name, SearchRequestDTO.class);
        return method.getAnnotation(Transactional.class);
    }
}

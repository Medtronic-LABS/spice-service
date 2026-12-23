package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * Open-in-view related behaviour of {@link HealthFacilityServiceImpl}: transaction boundaries and the id
 * projections that replace lazy collection reads. The remaining behaviour is covered by HealthFacilityServiceTest.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HealthFacilityServiceImplTest {

    @InjectMocks
    private HealthFacilityServiceImpl service;

    @Mock
    private HealthFacilityRepository healthFacilityRepository;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private com.mdtlabs.coreplatform.adminservice.util.SuperUserGuard superUserGuard;

    @Mock
    private com.mdtlabs.coreplatform.adminservice.service.ClinicalWorkflowService clinicalWorkflowService;

    @Mock
    private com.mdtlabs.coreplatform.adminservice.repository.VillageRepository villageRepository;

    @Mock
    private com.mdtlabs.coreplatform.adminservice.service.SimpleAppFacilityRegistrationService simpleAppFacilityRegistrationService;

    @Mock
    private com.mdtlabs.coreplatform.adminservice.repository.UserRepository userRepository;

    @Mock
    private com.mdtlabs.coreplatform.adminservice.service.FacilityWorkflowItemService facilityWorkflowItemService;

    private static Transactional transactional(String name, Class<?>... parameterTypes) throws NoSuchMethodException {
        Method method = HealthFacilityServiceImpl.class.getMethod(name, parameterTypes);
        return method.getAnnotation(Transactional.class);
    }

    @Test
    void createIsTransactionalAndReadsAreReadOnly() throws NoSuchMethodException {
        assertNotNull(transactional("createHealthFacility",
                com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO.class));
        assertNotNull(transactional("createHealthFacility",
                com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO.class, java.util.List.class));
        assertTrue(transactional("getHealthFacilities", SearchRequestDTO.class).readOnly());
        assertTrue(transactional("getHealthFacilitiesByCountryId", Long.class).readOnly());
        assertTrue(transactional("getHealthFacilitiesByTenants", List.class).readOnly());
        assertTrue(transactional("getHealthFacilitiesByChiefdomId", Long.class).readOnly());
        assertTrue(transactional("getHealthFacilitiesByChiefdomIds", List.class).readOnly());
        assertTrue(transactional("getHealthFacilitiesByDistrictIds", List.class).readOnly());
        assertTrue(transactional("getVillagesByFacility", List.class).readOnly());
        assertTrue(transactional("getDistrictHealthFacilitiesByTenantId", Long.class).readOnly());
        assertTrue(transactional("getHealthFacilityByTenantId", Long.class).readOnly());
        assertTrue(transactional("getHealthFacilityById", Long.class).readOnly());
        assertTrue(transactional("getFacilityVillageIdsByTenantId").readOnly());
    }

    @Test
    void aCreatedFacilityIsRecordedAsNotYetInSimpleApp() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO request =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO();
        request.setFhirId("888341");
        request.setClinicalWorkflowIds(new java.util.ArrayList<>());
        when(clinicalWorkflowService.getWorkflowsByIds(any())).thenReturn(new java.util.ArrayList<>());
        // UHIS-3577: only a signed-in caller who is not an Area Manager may create a facility.
        UserContextDTO caller = new UserContextDTO();
        caller.setId(1L);

        try (MockedStatic<UserContextHolder> userContext = Mockito.mockStatic(UserContextHolder.class)) {
            userContext.when(UserContextHolder::getUserDto).thenReturn(caller);

            HealthFacility created = service.createHealthFacility(request);

            assertEquals("888341", created.getFhirId());
            verify(healthFacilityRepository).save(created);
            verify(simpleAppFacilityRegistrationService).recordCreatedInUhis("888341");
        }
    }

    @Test
    void methodsThatCallRemoteServicesAreNotTransactional() throws NoSuchMethodException {
        assertEquals(null, transactional("updateHealthFacility",
                com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO.class));
        assertEquals(null, transactional("deactivateHealthFacility", SearchRequestDTO.class));
        assertEquals(null, transactional("activateHealthFacility", SearchRequestDTO.class));
        assertEquals(null, transactional("getHealthFacilityDetails", SearchRequestDTO.class));
        assertEquals(null, transactional("validateHealthFacility", SearchRequestDTO.class));
        assertEquals(null, transactional("deleteHealthFacilityAdmin", SearchRequestDTO.class));
    }

    @Test
    void deleteAdminSendsLinkedVillageIdsFromTheProjection() {
        TestDataProvider.init();
        try {
            TestDataProvider.getHealthFacilityStaticMock();
            SearchRequestDTO request = new SearchRequestDTO();
            request.setTenantIds(List.of(11L));
            when(healthFacilityRepository.findLinkedVillageIdsByTenantIds(List.of(11L))).thenReturn(List.of(3L, 4L));
            when(userServiceApiInterface.removeAdmin(anyString(), any(), anyString(), any()))
                    .thenReturn(ResponseEntity.ok(new UserResponseDTO()));

            service.deleteHealthFacilityAdmin(request);

            assertEquals(List.of(3L, 4L), request.getHealthFacilityLinkedVillages());
            verify(healthFacilityRepository, never()).findByTenantIdInAndIsDeleted(any(), org.mockito.ArgumentMatchers.anyBoolean());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void validateUsesTheLinkedVillageIdProjection() {
        TestDataProvider.init();
        try {
            TestDataProvider.getHealthFacilityStaticMock();
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            SearchRequestDTO request = new SearchRequestDTO();
            request.setHealthFacilityId(1L);
            request.setTenantId(1L);
            request.setLinkedVillageIds(List.of(3L));
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 1L, false, true))
                    .thenReturn(healthFacility);
            when(healthFacilityRepository.findLinkedVillageIdsByHealthFacilityId(healthFacility.getId()))
                    .thenReturn(List.of(3L));

            service.validateHealthFacility(request);

            verify(healthFacilityRepository).findLinkedVillageIdsByHealthFacilityId(healthFacility.getId());
        } finally {
            TestDataProvider.cleanUp();
        }
    }
}

package com.mdtlabs.coreplatform.adminservice.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.mdtlabs.coreplatform.adminservice.util.FacilityWorkflowAuditLogger;
import com.mdtlabs.coreplatform.adminservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.WorkflowItemDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityFilterDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.HealthFacilityListDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.adminservice.util.SuperUserGuard;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.HealthFacilityServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.ConfigVersionService;
import com.mdtlabs.coreplatform.adminservice.service.impl.HealthFacilityTransactionalService;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.OrganizationUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HealthFacilityServiceTest {
    
    @InjectMocks
    HealthFacilityServiceImpl healthFacilityService;

    @Mock
    ConfigVersionService configVersionService;

    @Mock
    FacilityWorkflowItemService facilityWorkflowItemService;

    @Mock
    FacilityWorkflowAuditLogger facilityWorkflowAuditLogger;

    @Mock
    UserServiceApiInterface userServiceApiInterface;

    @Mock
    HealthFacilityRepository healthFacilityRepository;

    @Mock
    VillageRepository villageRepository;

    @Mock
    ModelMapper modelMapper;

    @Mock
    ClinicalWorkflowService clinicalWorkflowService;

    @Mock
    OrganizationRepository organizationRepository;

    @Mock
    FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    OrganizationUtil organizationUtil;

    @Mock
    SimpleAppFacilityRegistrationService simpleAppFacilityRegistrationService;

    @Mock
    ShasthyaShebikaService shasthyaShebikaService;

    @Mock
    SuperUserGuard superUserGuard;

    @Mock
    GeoScopeService geoScopeService;

    @Mock
    HealthFacilityTransactionalService healthFacilityTransactionalService;

    @Mock
    UserRepository userRepository;

    @BeforeEach
    void setUpGeoScope() {
        org.mockito.Mockito.lenient().when(geoScopeService.isGeoScopedWithNoAccess()).thenReturn(false);
        org.mockito.Mockito.lenient().doNothing().when(geoScopeService).applyHealthFacilityListScope(any());
        org.mockito.Mockito.lenient().doNothing().when(geoScopeService).assertHealthFacilityAccessible(any());
        org.mockito.Mockito.lenient().doNothing().when(geoScopeService).assertDistrictAndChiefdomAccessible(any(), any());
        // UHIS-3577: none of these tests exercise an Area Manager caller unless noted otherwise.
        org.mockito.Mockito.lenient().when(userRepository.existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(any(), anyString()))
                .thenReturn(false);
    }

    @Test
    void isPostalCodeUnique_returnsTrue_whenPostalCodeNullOrBlank() {
        assertTrue(healthFacilityService.isPostalCodeUnique(null, null));
        assertTrue(healthFacilityService.isPostalCodeUnique("   ", 1L));
        verify(healthFacilityRepository, never()).findFirstByPostalCodeIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(anyString());
    }

    @Test
    void isPostalCodeUnique_returnsTrue_whenNoExistingFacility() {
        String postalCode = "12345";
        when(healthFacilityRepository.findFirstByPostalCodeIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(postalCode))
                .thenReturn(null);

        boolean result = healthFacilityService.isPostalCodeUnique(postalCode, null);

        assertTrue(result);
        verify(healthFacilityRepository, times(1))
                .findFirstByPostalCodeIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(postalCode);
    }

    @Test
    void isPostalCodeUnique_returnsFalse_whenExistingDifferentTenant() {
        String postalCode = "600019";
        HealthFacility existing = new HealthFacility();
        existing.setTenantId(2L);
        when(healthFacilityRepository.findFirstByPostalCodeIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(postalCode))
                .thenReturn(existing);

        boolean result = healthFacilityService.isPostalCodeUnique(postalCode, 1L);

        assertFalse(result);
    }

    @Test
    void isPostalCodeUnique_returnsTrue_whenExistingSameTenantExcluded() {
        String postalCode = "600019";
        HealthFacility existing = new HealthFacility();
        existing.setTenantId(1L);
        when(HealthFacilityServiceTest.this.healthFacilityRepository
                .findFirstByPostalCodeIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(postalCode))
                .thenReturn(existing);

        boolean result = healthFacilityService.isPostalCodeUnique(postalCode, 1L);

        assertTrue(result);
    }

    @Test
    void testcreateHealthFacility() {
        TestDataProvider.init();
        try {
            TestDataProvider.getStaticMock();
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
            requestDTO.setFhirId(TestConstants.STRING_ONE);
            List<Long> workflowIds = new ArrayList<>(Arrays.asList(1L));
            requestDTO.setClinicalWorkflowIds(workflowIds);
            requestDTO.setCustomizedWorkflowIds(workflowIds);
            List<ClinicalWorkflow> clinicalWorkflows = new ArrayList<>(Arrays.asList(TestDataProvider.getClinicalWorkflow()));

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            healthFacility.setClinicalWorkflows(clinicalWorkflows);
            healthFacility.setFhirId(TestConstants.STRING_ONE);
            List<Village> villages = List.of(TestDataProvider.getVillage());

            when(villageRepository.findByIdInAndIsDeletedAndIsActive(requestDTO.getLinkedVillageIds(), false, true)).thenReturn(villages);
            when(healthFacilityRepository.save(any(HealthFacility.class))).thenReturn(healthFacility);
            when(clinicalWorkflowService.getWorkflowsByIds(workflowIds)).thenReturn(clinicalWorkflows);
            when(fhirServiceApiInterface.createOrganization(anyString(), anyString(), anyString(), any(HealthFacilityRequestDTO.class))).thenReturn(requestDTO);

            HealthFacility response = healthFacilityService.createHealthFacility(requestDTO);
            assertNotNull(response);

            when(fhirServiceApiInterface.createOrganization(anyString(), anyString(), anyString(), any(HealthFacilityRequestDTO.class))).thenReturn(null);
            Assertions.assertNotNull(healthFacilityService.createHealthFacility(requestDTO));

            when(fhirServiceApiInterface.createOrganization(anyString(), anyString(), anyString(), any(HealthFacilityRequestDTO.class))).thenReturn(requestDTO);
            requestDTO.setFhirId(null);
            Assertions.assertNotNull(healthFacilityService.createHealthFacility(requestDTO));
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testgetHealthFacilityDetails() {
        TestDataProvider.init();
        try {
            SearchRequestDTO requestDTO = new SearchRequestDTO();
            requestDTO.setId(1L);
            requestDTO.setTenantId(1L);

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            HealthFacilityDTO healthFacilityDTO = new HealthFacilityDTO();
            healthFacilityDTO.setId(healthFacility.getId());
            healthFacilityDTO.setName(healthFacility.getName());

            TestDataProvider.getHealthFacilityStaticMock();
            List<UserResponseDTO> peerUsers = new ArrayList<>();
            when(userServiceApiInterface.getPeerSupervisors(anyString(), anyString(), anyString(),
                any(SearchRequestDTO.class))).thenReturn(ResponseEntity.ok(peerUsers));
            when(healthFacilityTransactionalService.getHealthFacilityDetails(requestDTO)).thenReturn(healthFacilityDTO);

            HealthFacilityDTO response = healthFacilityService.getHealthFacilityDetails(requestDTO);

            assertNotNull(response);
            assertEquals(healthFacility.getId(), response.getId());
            assertEquals(peerUsers, response.getPeerSupervisors());

            requestDTO.setId(null);
            assertThrows(BadRequestException.class, () -> healthFacilityService.getHealthFacilityDetails(requestDTO));

            requestDTO.setId(1L);
            requestDTO.setTenantId(null);
            assertThrows(BadRequestException.class, () -> healthFacilityService.getHealthFacilityDetails(requestDTO));

            requestDTO.setTenantId(1L);
            DataNotFoundException notFound = new DataNotFoundException(27007);
            when(healthFacilityTransactionalService.getHealthFacilityDetails(requestDTO)).thenThrow(notFound);
            assertThrows(DataNotFoundException.class, () -> healthFacilityService.getHealthFacilityDetails(requestDTO));
            verify(userServiceApiInterface, times(1)).getPeerSupervisors(anyString(), anyString(), anyString(), any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }


    @Test
    void testupdateHealthFacility() {
        ResponseEntity<Boolean> responseEntity = new ResponseEntity<>(Boolean.TRUE, HttpStatus.CREATED);
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(null);
            assertThrows(DataNotFoundException.class, () -> healthFacilityService.updateHealthFacility(requestDTO));

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
            when(healthFacilityRepository.save(healthFacility)).thenReturn(healthFacility);
            when(userServiceApiInterface.updateHealthFacilityOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), CommonUtil.getClient(), requestDTO)).thenReturn(responseEntity);
            when(userServiceApiInterface.updateHealthFacilityOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), CommonUtil.getClient(), requestDTO)).thenReturn(responseEntity);
            when(fhirServiceApiInterface.updateOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
            UserContextHolder.getUserDto().getClient(), requestDTO)).thenReturn(requestDTO);

            HealthFacility response = healthFacilityService.updateHealthFacility(requestDTO);
            assertNotNull(response);

            requestDTO.setName(null);
            requestDTO.setParentTenantId(null);
            response = healthFacilityService.updateHealthFacility(requestDTO);
            assertNotNull(response);

            requestDTO.setName("abcd");
            requestDTO.setParentTenantId(3l);
            response = healthFacilityService.updateHealthFacility(requestDTO);
            assertNotNull(response);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    private HealthFacilityRequestDTO stubbedUpdate(List<Long> workflowIds) {
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        requestDTO.setClinicalWorkflowIds(workflowIds);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
        when(healthFacilityRepository.save(healthFacility)).thenReturn(healthFacility);
        when(userServiceApiInterface.updateHealthFacilityOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), CommonUtil.getClient(), requestDTO)).thenReturn(new ResponseEntity<>(Boolean.TRUE, HttpStatus.CREATED));
        when(fhirServiceApiInterface.updateOrganization(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(), requestDTO)).thenReturn(requestDTO);
        return requestDTO;
    }

    @Test
    void changingTheTickedWorkflowsBumpsTheVersionAfterTheSave() {
        HealthFacilityRequestDTO requestDTO = stubbedUpdate(List.of(21L, 22L));
        when(healthFacilityRepository.findClinicalWorkflowIds(any())).thenReturn(Set.of(21L, 22L, 23L), Set.of(21L, 22L));

        healthFacilityService.updateHealthFacility(requestDTO);

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(healthFacilityRepository, configVersionService);
        order.verify(healthFacilityRepository).save(any(HealthFacility.class));
        order.verify(configVersionService).bump();
        // findClinicalWorkflowIds returns before then after; customized ids are empty in this stub
        org.mockito.Mockito.verify(facilityWorkflowAuditLogger).workflowsChanged(any(),
                org.mockito.ArgumentMatchers.eq(Set.of(21L, 22L, 23L)), org.mockito.ArgumentMatchers.eq(Set.of(21L, 22L)));
        TestDataProvider.cleanUp();
    }

    @Test
    void anEditThatLeavesTheTickedWorkflowsAloneDoesNotBump() {
        HealthFacilityRequestDTO requestDTO = stubbedUpdate(List.of(21L, 22L));
        when(healthFacilityRepository.findClinicalWorkflowIds(any())).thenReturn(Set.of(21L, 22L));

        healthFacilityService.updateHealthFacility(requestDTO);

        org.mockito.Mockito.verify(configVersionService, org.mockito.Mockito.never()).bump();
        TestDataProvider.cleanUp();
    }

    // ---- UHIS-4058: linked items on Create Health Facility ----

    private static ClinicalWorkflow workflow(Long id) {
        ClinicalWorkflow workflow = TestDataProvider.getClinicalWorkflow();
        workflow.setId(id);
        workflow.setModuleType(Constants.CLINICAL);
        return workflow;
    }

    /** Opens the static mocks: every caller closes them in a finally block. */
    private HealthFacilityRequestDTO stubbedCreate(List<ClinicalWorkflow> clinicalWorkflows) {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        List<Long> workflowIds = clinicalWorkflows.stream().map(ClinicalWorkflow::getId).toList();
        requestDTO.setClinicalWorkflowIds(workflowIds);
        requestDTO.setCustomizedWorkflowIds(null);
        when(clinicalWorkflowService.getWorkflowsByIds(workflowIds)).thenReturn(clinicalWorkflows);
        return requestDTO;
    }

    @Test
    void createSavesTheUncheckedItemsForItsWorkflowsAndBumps() {
        ClinicalWorkflow rmnch = workflow(4L);
        HealthFacilityRequestDTO requestDTO = stubbedCreate(List.of(rmnch));
        try {
            when(facilityWorkflowItemService.save(any(), org.mockito.ArgumentMatchers.eq(List.of("rmnch.kpi.pnc")),
                    org.mockito.ArgumentMatchers.eq(Set.of(rmnch.getId())))).thenReturn(true);

            assertNotNull(healthFacilityService.createHealthFacility(requestDTO, List.of("rmnch.kpi.pnc")));

            org.mockito.InOrder order = org.mockito.Mockito.inOrder(facilityWorkflowItemService, healthFacilityRepository,
                    configVersionService);
            order.verify(facilityWorkflowItemService).validate(List.of("rmnch.kpi.pnc"), List.of(rmnch.getId()));
            order.verify(healthFacilityRepository).save(any(HealthFacility.class));
            order.verify(facilityWorkflowItemService).save(any(), org.mockito.ArgumentMatchers.eq(List.of("rmnch.kpi.pnc")),
                    org.mockito.ArgumentMatchers.eq(Set.of(rmnch.getId())));
            order.verify(configVersionService).bump();
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void createFromAnOlderPageKeepsEveryItemOnAndDoesNotBump() {
        HealthFacilityRequestDTO requestDTO = stubbedCreate(List.of(workflow(4L)));
        try {
            assertNotNull(healthFacilityService.createHealthFacility(requestDTO));

            verify(facilityWorkflowItemService).validate(null, requestDTO.getClinicalWorkflowIds());
            verify(facilityWorkflowItemService).save(any(), org.mockito.ArgumentMatchers.isNull(), any());
            verify(configVersionService, never()).bump();
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void aRefusedItemStopsTheCreateBeforeAnythingIsSaved() {
        HealthFacilityRequestDTO requestDTO = stubbedCreate(List.of(workflow(4L)));
        try {
            org.mockito.Mockito.doThrow(new BadRequestException(1322)).when(facilityWorkflowItemService).validate(any(), any());

            List<String> unknown = List.of("nope");
            assertThrows(BadRequestException.class, () -> healthFacilityService.createHealthFacility(requestDTO, unknown));

            verify(healthFacilityRepository, never()).save(any());
            verify(facilityWorkflowItemService, never()).save(any(), any(), any());
            verify(configVersionService, never()).bump();
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void verifyRefusesABadItemBeforeTheNameCheck() {
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        List<String> unknown = List.of("nope");
        org.mockito.Mockito.doThrow(new BadRequestException(1322)).when(facilityWorkflowItemService)
                .validate(unknown, requestDTO.getClinicalWorkflowIds());

        assertThrows(BadRequestException.class, () -> healthFacilityService.verifyHealthFacility(requestDTO, unknown));

        org.mockito.Mockito.verifyNoInteractions(healthFacilityRepository);
    }

    @Test
    void verifyWithGoodItemsStillChecksTheName() {
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        requestDTO.setAppTypes(null);
        when(healthFacilityRepository.findByNameIgnoreCaseAndIsDeletedAndIsActive(requestDTO.getName(), false, true))
                .thenReturn(TestDataProvider.getHealthFacility());

        List<String> items = List.of("rmnch.kpi.pnc");
        assertThrows(com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException.class,
                () -> healthFacilityService.verifyHealthFacility(requestDTO, items));

        verify(facilityWorkflowItemService).validate(items, requestDTO.getClinicalWorkflowIds());
    }

    @Test
    void aNewFacilityGetsTheItemListOfTheItemService() {
        List<WorkflowItemDTO> items = List.of(new WorkflowItemDTO("rmnch.kpi.pnc", 4L, "KPI", "PNC", null, true));
        when(facilityWorkflowItemService.newFacilityItems()).thenReturn(items);

        assertEquals(items, healthFacilityService.getNewFacilityWorkflowItems());
    }

    @Test
    void uncheckingAKpiBumpsTheVersionThoughTheWorkflowsAreTheSame() {
        HealthFacilityRequestDTO requestDTO = stubbedUpdate(List.of(21L, 22L));
        when(healthFacilityRepository.findClinicalWorkflowIds(any())).thenReturn(Set.of(21L, 22L));
        when(facilityWorkflowItemService.save(any(), org.mockito.ArgumentMatchers.eq(List.of("ncd.kpi.linkage")), any())).thenReturn(true);

        healthFacilityService.updateHealthFacility(requestDTO, List.of("ncd.kpi.linkage"));

        org.mockito.Mockito.verify(configVersionService).bump();
        TestDataProvider.cleanUp();
    }

    @Test
    void aRefusedItemStopsTheUpdateBeforeAnythingIsSaved() {
        HealthFacilityRequestDTO requestDTO = stubbedUpdate(List.of(21L));
        org.mockito.Mockito.doThrow(new BadRequestException(20004)).when(facilityWorkflowItemService).validate(any(), any());

        List<String> unknown = List.of("nope");
        assertThrows(BadRequestException.class, () -> healthFacilityService.updateHealthFacility(requestDTO, unknown));

        org.mockito.Mockito.verify(healthFacilityRepository, org.mockito.Mockito.never()).save(any());
        org.mockito.Mockito.verifyNoInteractions(fhirServiceApiInterface);
        TestDataProvider.cleanUp();
    }

    @Test
    void aRequestWithoutWorkflowsDoesNotLookThemUpOrBump() {
        HealthFacilityRequestDTO requestDTO = stubbedUpdate(List.of());

        healthFacilityService.updateHealthFacility(requestDTO);

        org.mockito.Mockito.verify(healthFacilityRepository, org.mockito.Mockito.never()).findClinicalWorkflowIds(any());
        org.mockito.Mockito.verify(configVersionService, org.mockito.Mockito.never()).bump();
        org.mockito.Mockito.verifyNoInteractions(facilityWorkflowAuditLogger);
        TestDataProvider.cleanUp();
    }

    @Test
    void testGetHealthFacilities() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm("abc");
        requestDTO.setLimit(10);
        requestDTO.setUserBased(true);
        requestDTO.setTenantId(TestConstants.ONE);
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN,
                Sort.by("updatedAt").descending());
        TestDataProvider.init();
        try {
            TestDataProvider.getStaticMock();

            // Test Case 1: Valid search with results
            List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());
            // Create Page with 1 total element
            Page<HealthFacility> hfPage = new PageImpl<>(healthFacilities, pageable, 1L);
            List<Long> tenantIdsList = new ArrayList<>(Arrays.asList(TestConstants.ONE));
            Set<Long> tenantIds = Set.of(1L);
            List<HealthFacilityDTO> dtoList = List.of(TestDataProvider.getHealthFacilityDTO());

            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(organizationUtil.getParentChildTenantMap()).thenReturn(Map.of(TestConstants.ONE, tenantIdsList));
            when(healthFacilityRepository.getHealthFacilities(requestDTO.getSearchTerm(), requestDTO.getCountryId(), tenantIds,
                    pageable, requestDTO.getHealthFacilityTypes(), requestDTO.getDistrictIds(), requestDTO.getChiefdomIds(), Boolean.TRUE))
                    .thenReturn(hfPage);

            // Mock ModelMapper behavior
            ModelMapper mapper = new ModelMapper();
            when(modelMapper.getConfiguration()).thenReturn(mapper.getConfiguration());
            when(modelMapper.map(healthFacilities, new TypeToken<List<HealthFacilityDTO>>() {}.getType())).thenReturn(dtoList);

            ResponseListDTO<HealthFacilityDTO> response = healthFacilityService.getHealthFacilities(requestDTO);
            assertNotNull(response);

            // Test Case 2: Invalid search term
            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(false);
            
            response = healthFacilityService.getHealthFacilities(requestDTO);
            assertNotNull(response);

            // Test Case 3: Null page result
            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(healthFacilityRepository.getHealthFacilities(requestDTO.getSearchTerm(), requestDTO.getCountryId(), tenantIds,
                    pageable, requestDTO.getHealthFacilityTypes(), requestDTO.getDistrictIds(), requestDTO.getChiefdomIds(), Boolean.TRUE))
                    .thenReturn(null);

            response = healthFacilityService.getHealthFacilities(requestDTO);
            assertNotNull(response);

            // Test Case 4: Empty page result
            Page<HealthFacility> emptyPage = new PageImpl<>(new ArrayList<>(), pageable, 0);
            when(healthFacilityRepository.getHealthFacilities(requestDTO.getSearchTerm(), requestDTO.getCountryId(), tenantIds,
                    pageable, requestDTO.getHealthFacilityTypes(), requestDTO.getDistrictIds(), requestDTO.getChiefdomIds(), Boolean.TRUE))
                    .thenReturn(emptyPage);

            response = healthFacilityService.getHealthFacilities(requestDTO);
            assertNotNull(response);

        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testGetHealthFacilityListView() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        requestDTO.setSearchTerm("abc");
        requestDTO.setLimit(10);
        requestDTO.setUserBased(true);
        requestDTO.setTenantId(TestConstants.ONE);
        Pageable pageable = PageRequest.of(Constants.ZERO, TestConstants.TEN,
                Sort.by("updatedAt").descending());
        TestDataProvider.init();
        try {
            TestDataProvider.getStaticMock();

            List<Long> tenantIdsList = new ArrayList<>(Arrays.asList(TestConstants.ONE));
            Set<Long> tenantIds = Set.of(1L);

            // Test Case 1: Valid search with results, including a facility with no district/chiefdom
            HealthFacilityListDTO withLocation = new HealthFacilityListDTO(TestConstants.ONE, "abc", "PHU",
                    new DistrictDTO(TestConstants.ONE, "District 1"), new ChiefdomDTO(TestConstants.ONE, "Chiefdom 1"),
                    TestConstants.ONE, true);
            HealthFacilityListDTO withoutLocation = new HealthFacilityListDTO(TestConstants.TWO, "abcd", "CHP",
                    null, null, TestConstants.ONE, true);
            List<HealthFacilityListDTO> listViewDtos = List.of(withLocation, withoutLocation);
            Page<HealthFacilityListDTO> listViewPage = new PageImpl<>(listViewDtos, pageable, 2L);

            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            when(organizationUtil.getParentChildTenantMap()).thenReturn(Map.of(TestConstants.ONE, tenantIdsList));
            when(healthFacilityRepository.getHealthFacilityListView(requestDTO.getSearchTerm(), requestDTO.getCountryId(), tenantIds,
                    pageable, requestDTO.getHealthFacilityTypes(), requestDTO.getDistrictIds(), requestDTO.getChiefdomIds(), requestDTO.isIncludesDisabled()))
                    .thenReturn(listViewPage);

            ResponseListDTO<HealthFacilityListDTO> response = healthFacilityService.getHealthFacilityListView(requestDTO);
            assertNotNull(response);
            assertEquals(2L, response.getTotalCount());
            assertEquals(listViewDtos, response.getData());

            // Test Case 2: Invalid search term
            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(false);

            response = healthFacilityService.getHealthFacilityListView(requestDTO);
            assertNotNull(response);
            assertEquals(0L, response.getTotalCount());

            // Test Case 3: Empty page result
            when(CommonUtil.isValidSearchData(requestDTO.getSearchTerm(), Constants.SEARCH_TERM)).thenReturn(true);
            Page<HealthFacilityListDTO> emptyPage = new PageImpl<>(new ArrayList<>(), pageable, 0);
            when(healthFacilityRepository.getHealthFacilityListView(requestDTO.getSearchTerm(), requestDTO.getCountryId(), tenantIds,
                    pageable, requestDTO.getHealthFacilityTypes(), requestDTO.getDistrictIds(), requestDTO.getChiefdomIds(), requestDTO.isIncludesDisabled()))
                    .thenReturn(emptyPage);

            response = healthFacilityService.getHealthFacilityListView(requestDTO);
            assertNotNull(response);

        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testAddAdmin() {
        UserRequestDTO requestDTO = TestDataProvider.getUserRequestDTO();
        ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(new UserResponseDTO(), HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(userServiceApiInterface.addAdmin(CommonUtil.getAuthToken(),
                CommonUtil.getAuthCookie(), UserContextHolder.getUserDto().getClient(), requestDTO)).thenReturn(responseEntity);

        UserResponseDTO responseDTO =healthFacilityService.addHealthFacilityUser(requestDTO);
        assertNotNull(responseDTO);
        TestDataProvider.cleanUp();
    }

    @Test 
    void updateAdmin() {
        UserRequestDTO requestDTO = TestDataProvider.getUserRequestDTO();
        ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(new UserResponseDTO(), HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(userServiceApiInterface.updateAdmin(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), UserContextHolder.getUserDto().getClient(), requestDTO)).thenReturn(responseEntity);

        UserResponseDTO responseDTO =healthFacilityService.updateHealthFacilityUser(requestDTO);
        assertNotNull(responseDTO);
        TestDataProvider.cleanUp();

    }

    @Test
    void testDeleteAdmin () {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(new UserResponseDTO(), HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        doNothing().when(superUserGuard).assertNotSuperUserTarget(requestDTO.getId());
        when(userServiceApiInterface.removeAdmin(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), UserContextHolder.getUserDto().getClient(), requestDTO)).thenReturn(responseEntity);

        UserResponseDTO responseDTO =healthFacilityService.deleteHealthFacilityAdmin(requestDTO);
        assertNotNull(responseDTO);

        requestDTO.setTenantIds(List.of(1l,2l,3l));
        List<HealthFacility> healthFacilityList = List.of(TestDataProvider.getHealthFacility());
        when(healthFacilityRepository.findByTenantIdInAndIsDeleted(
                requestDTO.getTenantIds(), Boolean.FALSE)).thenReturn(healthFacilityList);
        responseDTO =healthFacilityService.deleteHealthFacilityAdmin(requestDTO);
        assertNotNull(responseDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void testDeleteAdmin_SuperUser_ThrowsException() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        doThrow(new DataNotAcceptableException(2036))
                .when(superUserGuard).assertNotSuperUserTarget(requestDTO.getId());

        assertThrows(DataNotAcceptableException.class,
                () -> healthFacilityService.deleteHealthFacilityAdmin(requestDTO));
        verify(userServiceApiInterface, never()).removeAdmin(any(), any(), any(), any());
    }

    @Test
    void testDeactivateAdmin_SuperUser_ThrowsException() {
        SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
        doThrow(new DataNotAcceptableException(2036))
                .when(superUserGuard).assertNotSuperUserTarget(requestDTO.getId());

        assertThrows(DataNotAcceptableException.class,
                () -> healthFacilityService.deactivateHealthFacilityAdmin(requestDTO));
        verify(userServiceApiInterface, never()).deactivateAdmin(any(), any(), any(), any());
    }

    @Test
    void getHealthFacilitiesByCountryId() {
        Long countryId = 1l;
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByCountryIdAndIsDeleted(countryId, false)).thenReturn(healthFacilities);

        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByCountryId(countryId);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilitiesByTenants() {
        List<Long> tenantIds = List.of(4l);
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByTenantIdInAndIsDeleted(tenantIds, false)).thenReturn(healthFacilities);
        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByTenants(tenantIds);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilitiesByChiefdomId() {
        Long chiefdomId = 1l;
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByChiefdomIdAndIsDeletedAndIsActive(chiefdomId, false, true)).thenReturn(healthFacilities);
        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByChiefdomId(chiefdomId);
        assertNotNull(response);
    }

    @Test
    void getHealthFacilitiesByChiefdomIds_returnsEmptyWhenNullOrEmpty() {
        assertTrue(healthFacilityService.getHealthFacilitiesByChiefdomIds(null).isEmpty());
        assertTrue(healthFacilityService.getHealthFacilitiesByChiefdomIds(List.of()).isEmpty());
        verify(healthFacilityRepository, never()).findByChiefdomIdInAndIsDeletedAndIsActive(anyList(), anyBoolean(), anyBoolean());
    }

    @Test
    void getHealthFacilitiesByChiefdomIds_callsRepositoryWithDistinctNonNullIds() {
        List<Long> ids = Arrays.asList(1L, null, 1L, 2L);
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByChiefdomIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true)).thenReturn(healthFacilities);

        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByChiefdomIds(ids);
        assertNotNull(response);
        verify(healthFacilityRepository).findByChiefdomIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true);
    }

    @Test
    void getHealthFacilitiesByDistrictIds_returnsEmptyWhenNullOrEmpty() {
        assertTrue(healthFacilityService.getHealthFacilitiesByDistrictIds(null).isEmpty());
        assertTrue(healthFacilityService.getHealthFacilitiesByDistrictIds(List.of()).isEmpty());
        verify(healthFacilityRepository, never()).findByDistrictIdInAndIsDeletedAndIsActive(anyList(), anyBoolean(), anyBoolean());
    }

    @Test
    void getHealthFacilitiesByDistrictIds_callsRepositoryWithDistinctNonNullIds() {
        List<Long> ids = Arrays.asList(1L, null, 1L, 2L);
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByDistrictIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true)).thenReturn(healthFacilities);

        List<HealthFacilityDTO> response = healthFacilityService.getHealthFacilitiesByDistrictIds(ids);
        assertNotNull(response);
        verify(healthFacilityRepository).findByDistrictIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true);
    }

    @Test
    void getVillagesByFacility() {
        List<Long> tenantIds = List.of(4l);
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByTenantIdInAndIsDeleted(tenantIds, false)).thenReturn(healthFacilities);
        List<VillageDTO> response = healthFacilityService.getVillagesByFacility(tenantIds);
        assertNotNull(response);

        when(healthFacilityRepository.findByTenantIdInAndIsDeleted(tenantIds, false)).thenReturn(null);
        response = healthFacilityService.getVillagesByFacility(tenantIds);
        assertNotNull(response);

    }

    @Test
    void shouldReturnAllHealthFacilitiesWhenExist() {
        List<HealthFacility> mockFacilities = new ArrayList<>();
        HealthFacility mockFacility = new HealthFacility();
        mockFacilities.add(mockFacility);

        when(healthFacilityRepository.findAllByIsDeletedFalseAndIsActiveTrue()).thenReturn(mockFacilities);

        List<HealthFacilityDTO> response = healthFacilityService.getAllHealthFacilities();

        verify(healthFacilityRepository, times(1)).findAllByIsDeletedFalseAndIsActiveTrue();
        assertNotNull(response);
        assertEquals(1, response.size());
    }

    @Test
    void shouldReturnEmptyListWhenNoHealthFacilitiesExist() {
        List<HealthFacility> mockFacilities = new ArrayList<>();

        when(healthFacilityRepository.findAllByIsDeletedFalseAndIsActiveTrue()).thenReturn(mockFacilities);

        List<HealthFacilityDTO> response = healthFacilityService.getAllHealthFacilities();

        verify(healthFacilityRepository, times(1)).findAllByIsDeletedFalseAndIsActiveTrue();
        assertNotNull(response);
        assertTrue(response.isEmpty());
    }

    @Test
    void validateHealthFacility() {
        TestDataProvider.init();
        try {
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            requestDTO.setHealthFacilityId(1L);
            requestDTO.setTenantId(1L);
            requestDTO.setLinkedVillageIds(List.of(1L));

            // Mock health facility repository
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                requestDTO.getHealthFacilityId(), 
                requestDTO.getTenantId(), 
                false, 
                true
            )).thenReturn(healthFacility);

            TestDataProvider.getHealthFacilityStaticMock();
            when(userServiceApiInterface.validatePeerSupervisors(
                anyString(),
                anyString(),
                anyString(),
                any(SearchRequestDTO.class)
            )).thenReturn(new ResponseEntity<>(Boolean.TRUE, HttpStatus.OK));
            when(villageRepository.existsUserLinkedVillagesInTenant(anyList(), anyLong())).thenReturn(false);
            when(villageRepository.existsSsSubVillageAssignmentsForVillagesInTenant(anyList(), anyLong())).thenReturn(false);

            healthFacilityService.validateHealthFacility(requestDTO);

            verify(userServiceApiInterface).validatePeerSupervisors(
                anyString(),
                anyString(),
                anyString(),
                any(SearchRequestDTO.class)
            );
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void validateHealthFacilityThrowsWhenRemovedUnionIsInUse() {
        TestDataProvider.init();
        try {
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            requestDTO.setHealthFacilityId(1L);
            requestDTO.setTenantId(1L);
            requestDTO.setLinkedVillageIds(List.of());

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                    requestDTO.getHealthFacilityId(),
                    requestDTO.getTenantId(),
                    false,
                    true
            )).thenReturn(healthFacility);

            TestDataProvider.getHealthFacilityStaticMock();
            when(healthFacilityRepository.findLinkedVillageIdsByHealthFacilityId(any()))
                    .thenReturn(List.of(1L));
            when(villageRepository.existsUserLinkedVillagesInTenant(List.of(1L), requestDTO.getTenantId()))
                    .thenReturn(true);

            assertThrows(BadRequestException.class, () -> healthFacilityService.validateHealthFacility(requestDTO));
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void updateHealthFacilityThrowsWhenRemovedUnionIsInUse() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
            requestDTO.setId(1L);
            requestDTO.setLinkedVillageIds(List.of());

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                    requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
            when(healthFacilityRepository.findLinkedVillageIdsByHealthFacilityId(any()))
                    .thenReturn(List.of(1L));
            when(villageRepository.existsUserLinkedVillagesInTenant(List.of(1L), requestDTO.getTenantId()))
                    .thenReturn(true);

            assertThrows(BadRequestException.class, () -> healthFacilityService.updateHealthFacility(requestDTO));
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void updateHealthFacilityAllowsRemovalWhenUnionIsNotInUse() {
        ResponseEntity<Boolean> responseEntity = new ResponseEntity<>(Boolean.TRUE, HttpStatus.CREATED);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
            requestDTO.setId(1L);
            requestDTO.setLinkedVillageIds(List.of());

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(
                    requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
            when(healthFacilityRepository.save(healthFacility)).thenReturn(healthFacility);
            when(healthFacilityRepository.findLinkedVillageIdsByHealthFacilityId(any()))
                    .thenReturn(List.of(1L));
            when(villageRepository.existsUserLinkedVillagesInTenant(List.of(1L), requestDTO.getTenantId()))
                    .thenReturn(false);
            when(villageRepository.existsSsSubVillageAssignmentsForVillagesInTenant(List.of(1L), requestDTO.getTenantId()))
                    .thenReturn(false);
            when(userServiceApiInterface.updateHealthFacilityOrganization(
                    CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(), CommonUtil.getClient(), requestDTO))
                    .thenReturn(responseEntity);
            when(fhirServiceApiInterface.updateOrganization(
                    CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                    UserContextHolder.getUserDto().getClient(), requestDTO)).thenReturn(requestDTO);

            HealthFacility response = healthFacilityService.updateHealthFacility(requestDTO);
            assertNotNull(response);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getFacilityVillageIdsByTenantId() {
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        when(healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(TestConstants.ONE)).thenReturn(healthFacility);

        List<Long> response = healthFacilityService.getFacilityVillageIdsByTenantId();
        Assertions.assertNotNull(response);
        assertEquals(TestConstants.ONE, response.size());

        healthFacility.setLinkedVillages(new ArrayList<>());
        when(healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(TestConstants.ONE)).thenReturn(healthFacility);

        response = healthFacilityService.getFacilityVillageIdsByTenantId();
        Assertions.assertNotNull(response);
        assertEquals(TestConstants.ZERO, response.size());

        healthFacility.setLinkedVillages(null);
        when(healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(TestConstants.ONE)).thenReturn(healthFacility);

        response = healthFacilityService.getFacilityVillageIdsByTenantId();
        Assertions.assertEquals(new ArrayList<>(), response);

        when(healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(TestConstants.ONE)).thenReturn(null);
        assertThrows(DataNotFoundException.class, () -> healthFacilityService.getFacilityVillageIdsByTenantId());
        TestDataProvider.cleanUp();
    }

    @Test
    void testGetHealthFacilitiesFilter() {
        TestDataProvider.init();
        try {
            // Given
            SearchRequestDTO filterDTO = new SearchRequestDTO();
            filterDTO.setTenantId(1L);
            filterDTO.setSearchTerm("test");
            filterDTO.setLimit(10);
            filterDTO.setSkip(0);

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            List<HealthFacility> healthFacilities = List.of(healthFacility);
            Page<HealthFacility> page = new PageImpl<>(healthFacilities);

            // Mock parent-child tenant map
            Map<Long, List<Long>> parentChildMap = new HashMap<>();
            parentChildMap.put(1L, List.of(1L, 2L, 3L));
            when(organizationUtil.getParentChildTenantMap()).thenReturn(parentChildMap);

            // Mock repository call
            when(healthFacilityRepository.getHealthFacilities(
                anyString(), 
                anyLong(), 
                any(Set.class), 
                any(Pageable.class),
                anyList(),
                anyList(),
                anyList(),
                anyBoolean()
            )).thenReturn(page);

            // Mock model mapper for list mapping
            List<HealthFacilityFilterDTO> mappedDTOs = List.of(new HealthFacilityFilterDTO());
            when(modelMapper.map(any(), eq(new TypeToken<List<HealthFacilityFilterDTO>>() {}.getType()))).thenReturn(mappedDTOs);

            // When
            ResponseListDTO<HealthFacilityFilterDTO> result = healthFacilityService.getHealthFacilitiesFilter(filterDTO);

            // Then
            assertNotNull(result);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testGetHealthFacilitiesFilterWithTenantIds() {
        TestDataProvider.init();
        try {
            // Given
            SearchRequestDTO filterDTO = new SearchRequestDTO();
            filterDTO.setTenantIds(List.of(1L, 2L));
            filterDTO.setSearchTerm("test");
            filterDTO.setLimit(10);
            filterDTO.setSkip(0);

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            List<HealthFacility> healthFacilities = List.of(healthFacility);
            Page<HealthFacility> page = new PageImpl<>(healthFacilities);

            // Mock parent-child tenant map
            Map<Long, List<Long>> parentChildMap = new HashMap<>();
            parentChildMap.put(1L, List.of(1L, 2L, 3L));
            parentChildMap.put(2L, List.of(2L, 4L, 5L));
            when(organizationUtil.getParentChildTenantMap()).thenReturn(parentChildMap);

            // Mock repository call
            when(healthFacilityRepository.getHealthFacilities(
                anyString(), 
                anyLong(), 
                any(Set.class), 
                any(Pageable.class),
                anyList(),
                anyList(),
                anyList(),
                anyBoolean()
            )).thenReturn(page);

            // Mock model mapper for list mapping
            List<HealthFacilityFilterDTO> mappedDTOs = List.of(new HealthFacilityFilterDTO());
            when(modelMapper.map(any(), eq(new TypeToken<List<HealthFacilityFilterDTO>>() {}.getType()))).thenReturn(mappedDTOs);

            // When
            ResponseListDTO<HealthFacilityFilterDTO> result = healthFacilityService.getHealthFacilitiesFilter(filterDTO);

            // Then
            assertNotNull(result);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testGetHealthFacilitiesFilterWithNullIds() {
        TestDataProvider.init();
        try {
            // Given
            SearchRequestDTO filterDTO = new SearchRequestDTO();
            filterDTO.setSearchTerm("test");
            filterDTO.setLimit(10);
            filterDTO.setSkip(0);

            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            List<HealthFacility> healthFacilities = List.of(healthFacility);
            Page<HealthFacility> page = new PageImpl<>(healthFacilities);

            // Mock parent-child tenant map
            Map<Long, List<Long>> parentChildMap = new HashMap<>();
            when(organizationUtil.getParentChildTenantMap()).thenReturn(parentChildMap);

            // Mock repository call
            when(healthFacilityRepository.getHealthFacilities(
                anyString(), 
                anyLong(), 
                any(Set.class), 
                any(Pageable.class),
                anyList(),
                anyList(),
                anyList(),
                anyBoolean()
            )).thenReturn(page);

            // Mock model mapper for list mapping
            List<HealthFacilityFilterDTO> mappedDTOs = List.of(new HealthFacilityFilterDTO());
            when(modelMapper.map(any(), eq(new TypeToken<List<HealthFacilityFilterDTO>>() {}.getType()))).thenReturn(mappedDTOs);

            // When
            ResponseListDTO<HealthFacilityFilterDTO> result = healthFacilityService.getHealthFacilitiesFilter(filterDTO);

            // Then
            assertNotNull(result);
        } finally {
            TestDataProvider.cleanUp();
        }
    }
    
    @Test
    void getHealthFacilityByFhirIdTest() {
        TestDataProvider.init();
        try {
            // Test Case 1: Successful retrieval
            RequestDTO requestDTO = new RequestDTO();
            requestDTO.setFhirId("test-fhir-id");
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            
            when(healthFacilityRepository.findByFhirIdAndIsDeletedFalseAndIsActiveTrue(anyString())).thenReturn(healthFacility);

            HealthFacilityRequestDTO result = healthFacilityService.getHealthFacilityByFhirId(requestDTO);
            assertNotNull(result);
            assertEquals(healthFacility.getChiefdom(), result.getChiefdom());
            assertEquals(healthFacility.getDistrict(), result.getDistrict());
            assertEquals(healthFacility.getFhirId(), result.getFhirId());
            assertNull(result.getLinkedVillageIds());

            // Test Case 2: Null health facility
            when(healthFacilityRepository.findByFhirIdAndIsDeletedFalseAndIsActiveTrue(anyString())).thenReturn(null);
            
            assertThrows(DataNotFoundException.class, () -> 
                healthFacilityService.getHealthFacilityByFhirId(requestDTO)
            );

            verify(healthFacilityRepository, times(2)).findByFhirIdAndIsDeletedFalseAndIsActiveTrue(anyString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void deleteHealthFacilityTest() {
        TestDataProvider.init();
        try {
            TestDataProvider.getStaticMock();
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();
            HealthFacility healthFacility =TestDataProvider.getHealthFacility();
            healthFacility.setFhirId("1234");
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(), requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
            String response = healthFacilityService.deleteHealthFacility(requestDTO);
            assertEquals("1234",response);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void activateOrDeactivateHealthFacility() {
        Long countryId = TestConstants.ONE;
        Long districtId = TestConstants.ONE;
        Long chiefdomId = TestConstants.ONE;
        boolean isActive = Boolean.TRUE;
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.setActive(isActive);
        List<HealthFacility> healthFacilities = List.of(healthFacility);
        //when
        when(healthFacilityRepository.findHealthFacilityDistrict(countryId, districtId, chiefdomId, !isActive)).thenReturn(healthFacilities);
        when(healthFacilityRepository.saveAll(healthFacilities)).thenReturn(healthFacilities);
        //then
        List<HealthFacility> response = healthFacilityService.activateOrDeactivateHealthFacility(countryId, districtId, chiefdomId, isActive);
        Assertions.assertNotNull(response);
    }

    @Test
    void getCountByDistrictIds() {
        List<Long> countyIds = List.of(TestConstants.ONE, TestConstants.TWO);
        //when
        when(healthFacilityRepository.getCountByDistrictIds(countyIds)).thenReturn(any());
        //then
        List<Map<String, Object>> response = healthFacilityService.getCountByDistrictIds(countyIds);
        Assertions.assertNull(response);
        Mockito.verify(healthFacilityRepository).getCountByDistrictIds(countyIds);
    }

    @Test
    void testGetHealthFacilityCountByChiefdomIds() {
        List<Long> chiefdomIds = List.of(1L, 2L);
        List<Map<String, Object>> expectedCounts = List.of(
            Map.of("chiefdom_id", 1L, "count", 5L),
            Map.of("chiefdom_id", 2L, "count", 3L)
        );

        when(healthFacilityRepository.getHealthFacilityCountByChiefdomIds(chiefdomIds, true))
            .thenReturn(expectedCounts);

        List<Map<String, Object>> result = healthFacilityService.getHealthFacilityCountByChiefdomIds(chiefdomIds, true);
        assertEquals(expectedCounts, result);
        verify(healthFacilityRepository).getHealthFacilityCountByChiefdomIds(chiefdomIds, true);
    }

    @Test
    void testGetHealthFacilitiesByIds() {
        Set<Long> ids = Set.of(1L, 2L);
        Set<HealthFacility> expectedFacilities = Set.of(TestDataProvider.getHealthFacility());

        when(healthFacilityRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true))
            .thenReturn(expectedFacilities);

        Set<HealthFacility> result = healthFacilityService.getHealthFacilitiesByIds(ids);
        assertEquals(expectedFacilities, result);
        verify(healthFacilityRepository).findByIdInAndIsDeletedAndIsActive(ids, false, true);
    }

    @Test
    void testGetHealthFacilityByTenantId() {
        Long tenantId = 1L;
        HealthFacility expectedFacility = TestDataProvider.getHealthFacility();

        when(healthFacilityRepository.findByTenantIdAndIsDeletedFalseAndIsActiveTrue(tenantId))
            .thenReturn(expectedFacility);

        HealthFacility result = healthFacilityService.getHealthFacilityByTenantId(tenantId);
        assertEquals(expectedFacility, result);
        verify(healthFacilityRepository).findByTenantIdAndIsDeletedFalseAndIsActiveTrue(tenantId);
    }

    @Test
    void testGetHealthFacilityById() {
        Long id = 1L;
        HealthFacility expectedFacility = TestDataProvider.getHealthFacility();

        when(healthFacilityRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id))
            .thenReturn(expectedFacility);

        HealthFacility result = healthFacilityService.getHealthFacilityById(id);
        assertEquals(expectedFacility, result);
        verify(healthFacilityRepository).findByIdAndIsDeletedFalseAndIsActiveTrue(id);

        // Test with null id
        assertThrows(BadRequestException.class, () -> healthFacilityService.getHealthFacilityById(null));

        // Test with zero id
        assertThrows(BadRequestException.class, () -> healthFacilityService.getHealthFacilityById(0L));
    }

    @Test
    void testGetDistrictHealthFacilitiesByTenantId() {
        Long tenantId = 1L;
        List<HealthFacility> healthFacilities = List.of(TestDataProvider.getHealthFacility());
        List<HealthFacilityDTO> expectedDTOs = List.of(TestDataProvider.getHealthFacilityDTO());

        when(healthFacilityRepository.findDistrictFacilitiesByTenantId(tenantId))
            .thenReturn(healthFacilities);
        when(modelMapper.map(any(HealthFacility.class), eq(HealthFacilityDTO.class)))
            .thenReturn(expectedDTOs.get(0));

        List<HealthFacilityDTO> result = healthFacilityService.getDistrictHealthFacilitiesByTenantId(tenantId);
        assertEquals(expectedDTOs, result);
        verify(healthFacilityRepository).findDistrictFacilitiesByTenantId(tenantId);
    }

    @Test
    void testGetAllHealthFacilityIds() {
        List<String> expectedIds = List.of("1", "2", "3");

        when(healthFacilityRepository.getAllHealthFacilityIds())
            .thenReturn(expectedIds);

        List<String> result = healthFacilityService.getAllHealthFacilityIds();
        assertEquals(expectedIds, result);
        verify(healthFacilityRepository).getAllHealthFacilityIds();
    }

    @Test
    void testActivateHealthFacility() {
        TestDataProvider.init();
        try {
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(1L);
            TestDataProvider.getHealthFacilityStaticMock();
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 1L, false, false))
                .thenReturn(healthFacility);
            when(userServiceApiInterface.activateHealthFacilityUser(anyString(), anyString(), anyString(),
                any(SearchRequestDTO.class))).thenReturn(new ResponseEntity<>(HttpStatus.OK));

            healthFacilityService.activateHealthFacility(request);

            org.mockito.InOrder inOrder = Mockito.inOrder(geoScopeService, userServiceApiInterface,
                healthFacilityTransactionalService);
            inOrder.verify(geoScopeService).assertHealthFacilityAccessible(healthFacility);
            inOrder.verify(userServiceApiInterface).activateHealthFacilityUser(anyString(), anyString(), anyString(), eq(request));
            inOrder.verify(healthFacilityTransactionalService).activateHealthFacility(request);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testDeactivateHealthFacility() {
        TestDataProvider.init();
        try {
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(1L);
            TestDataProvider.getHealthFacilityStaticMock();
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 1L, false, true))
                .thenReturn(healthFacility);
            when(userServiceApiInterface.deactivateHealthFacilityUser(anyString(), anyString(), anyString(),
                any(SearchRequestDTO.class))).thenReturn(new ResponseEntity<>(HttpStatus.OK));

            healthFacilityService.deactivateHealthFacility(request);

            org.mockito.InOrder inOrder = Mockito.inOrder(geoScopeService, userServiceApiInterface,
                healthFacilityTransactionalService);
            inOrder.verify(geoScopeService).assertHealthFacilityAccessible(healthFacility);
            inOrder.verify(userServiceApiInterface).deactivateHealthFacilityUser(anyString(), anyString(), anyString(), eq(request));
            inOrder.verify(healthFacilityTransactionalService).deactivateHealthFacility(request);
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testActivateHealthFacilityAdmin() {
        TestDataProvider.init();
        try {
            // Given
            UserRequestDTO request = TestDataProvider.getUserRequestDTO();
            request.setId(1L);
            UserResponseDTO expectedResponse = new UserResponseDTO();

            // Test case 1: Multiple health facilities - should pass
            List<HealthFacility> multipleHealthFacilities = Arrays.asList(
                TestDataProvider.getHealthFacility(),
                TestDataProvider.getHealthFacility()
            );
            when(healthFacilityRepository.findAllHealthFAcilityByUserId(request.getId()))
                .thenReturn(multipleHealthFacilities);

            TestDataProvider.getHealthFacilityStaticMock();
            when(userServiceApiInterface.activateAdmin(
                anyString(),
                anyString(),
                anyString(),
                eq(request)
            )).thenReturn(new ResponseEntity<>(expectedResponse, HttpStatus.OK));

            UserResponseDTO response = healthFacilityService.activateHealthFacilityAdmin(request);
            assertEquals(expectedResponse, response);

            // Test case 2: Single active health facility - should pass
            List<HealthFacility> singleActiveHealthFacility = List.of(TestDataProvider.getHealthFacility());
            when(healthFacilityRepository.findAllHealthFAcilityByUserId(request.getId()))
                .thenReturn(singleActiveHealthFacility);

            response = healthFacilityService.activateHealthFacilityAdmin(request);
            assertEquals(expectedResponse, response);

            // Test case 3: Single inactive health facility - should throw exception
            HealthFacility inactiveHealthFacility = TestDataProvider.getHealthFacility();
            inactiveHealthFacility.setActive(false);
            List<HealthFacility> singleInactiveHealthFacility = List.of(inactiveHealthFacility);
            when(healthFacilityRepository.findAllHealthFAcilityByUserId(request.getId()))
                .thenReturn(singleInactiveHealthFacility);

            assertThrows(DataConflictException.class, () -> 
                healthFacilityService.activateHealthFacilityAdmin(request)
            );

            verify(userServiceApiInterface, times(2)).activateAdmin(
                anyString(),
                anyString(),
                anyString(),
                eq(request)
            );
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testVerifyHealthFacility() {
        TestDataProvider.init();
        try {
            HealthFacilityRequestDTO request = TestDataProvider.getHealthFacilityRequestDTO();
            request.setPostalCode("12345");
            request.setName("Test Facility");
            Country country = TestDataProvider.getCountry();
            country.setId(1L);
            request.setCountry(country);

            // Test Case 1: Community App - No existing facility
            request.setAppTypes(List.of(Constants.APP_TYPE_COMMUNITY));
            TestDataProvider.getStaticMock();
            when(CommonUtil.isCommunityApp(request.getAppTypes())).thenReturn(true);
            when(healthFacilityRepository.findByCodeAndCountryIdAndIsDeletedFalseAndIsActiveTrue(
                request.getPostalCode(), 
                request.getCountry().getId()
            )).thenReturn(null);

            healthFacilityService.verifyHealthFacility(request);

            // Test Case 2: Community App - Existing facility should throw exception
            List<HealthFacility> existingFacilities = List.of(TestDataProvider.getHealthFacility());
            when(healthFacilityRepository.findByCodeAndCountryIdAndIsDeletedFalseAndIsActiveTrue(
                request.getPostalCode(), 
                request.getCountry().getId()
            )).thenReturn(existingFacilities);

            assertThrows(DataConflictException.class, () -> 
                healthFacilityService.verifyHealthFacility(request)
            );

            // Test Case 3: Non-Community App - No existing facility
            request.setAppTypes(List.of("OTHER_APP"));
            when(CommonUtil.isCommunityApp(request.getAppTypes())).thenReturn(false);
            when(healthFacilityRepository.findByNameIgnoreCaseAndIsDeletedAndIsActive(
                request.getName(),
                false,
                true
            )).thenReturn(null);

            healthFacilityService.verifyHealthFacility(request);

            // Test Case 4: Non-Community App - Existing facility should throw exception
            HealthFacility existingFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByNameIgnoreCaseAndIsDeletedAndIsActive(
                request.getName(),
                false,
                true
            )).thenReturn(existingFacility);

            assertThrows(DataConflictException.class, () -> 
                healthFacilityService.verifyHealthFacility(request)
            );

            // Verify repository calls - using atLeast since the method may be called multiple times
            verify(healthFacilityRepository, times(2)).findByCodeAndCountryIdAndIsDeletedFalseAndIsActiveTrue(
                request.getPostalCode(), 
                request.getCountry().getId()
            );
            verify(healthFacilityRepository, times(2)).findByNameIgnoreCaseAndIsDeletedAndIsActive(
                request.getName(),
                false,
                true
            );
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void testGetHealthFacilityCountByCountryIds() {
        // Given
        List<Long> countryIds = List.of(1L, 2L);
        List<Map<String, Object>> expectedCounts = List.of(
            Map.of("country_id", 1L, "count", 5L),
            Map.of("country_id", 2L, "count", 3L)
        );

        // When
        when(healthFacilityRepository.getHealthFacilityCountByCountryIds(countryIds, true))
            .thenReturn(expectedCounts);

        // Then
        List<Map<String, Object>> result = healthFacilityService.getHealthFacilityCountByCountryIds(countryIds, true);
        
        // Verify
        assertEquals(expectedCounts, result);
        verify(healthFacilityRepository).getHealthFacilityCountByCountryIds(countryIds, true);
    }

    @Test
    void testDeactivateHealthFacilityAdmin() {
        TestDataProvider.init();
        try {
            // Given
            SearchRequestDTO request = TestDataProvider.getSearchRequestDTO();
            UserResponseDTO expectedResponse = TestDataProvider.getUserResponseDTO();
            ResponseEntity<UserResponseDTO> responseEntity = new ResponseEntity<>(expectedResponse, HttpStatus.OK);

            // Setup static mocks
            TestDataProvider.getStaticMock();

            doNothing().when(superUserGuard).assertNotSuperUserTarget(request.getId());

            // When
            when(userServiceApiInterface.deactivateAdmin(
                CommonUtil.getAuthToken(),
                CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(),
                request
            )).thenReturn(responseEntity);

            // Then
            UserResponseDTO result = healthFacilityService.deactivateHealthFacilityAdmin(request);

            // Verify
            assertEquals(expectedResponse, result);
            verify(userServiceApiInterface).deactivateAdmin(
                CommonUtil.getAuthToken(),
                CommonUtil.getAuthCookie(),
                UserContextHolder.getUserDto().getClient(),
                request
            );
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    /**
     * UHIS-3577: Area Managers may only view health facilities in their assigned area. spice_web
     * hides create/update/activate/deactivate/delete for the role, but {@link Constants#WEB_BYPASS_ROLES}
     * skip the {@code api_role_permission} check entirely, so these assert the server-side half of
     * that restriction rejects the role directly.
     */
    private UserContextDTO areaManagerContext() {
        UserContextDTO caller = new UserContextDTO();
        caller.setId(TestConstants.ONE);
        Role role = new Role();
        role.setName(Constants.ROLE_AREA_MANAGER);
        caller.setRoles(List.of(role));
        return caller;
    }

    @Test
    void createHealthFacilityThrowsForbiddenForAreaManager() {
        UserContextDTO areaManager = areaManagerContext();
        try (MockedStatic<UserContextHolder> userContextHolderMock = Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(areaManager);
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();

            assertThrows(ForbiddenException.class, () -> healthFacilityService.createHealthFacility(requestDTO));
            verify(healthFacilityRepository, never()).save(any());
        }
    }

    @Test
    void updateHealthFacilityThrowsForbiddenForAreaManager() {
        UserContextDTO areaManager = areaManagerContext();
        try (MockedStatic<UserContextHolder> userContextHolderMock = Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(areaManager);
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();

            assertThrows(ForbiddenException.class, () -> healthFacilityService.updateHealthFacility(requestDTO));
            verify(healthFacilityRepository, never()).findByIdAndTenantIdAndIsDeletedAndIsActive(any(), any(), anyBoolean(), anyBoolean());
            verify(healthFacilityRepository, never()).save(any());
        }
    }

    @Test
    void deleteHealthFacilityThrowsForbiddenForAreaManager() {
        UserContextDTO areaManager = areaManagerContext();
        try (MockedStatic<UserContextHolder> userContextHolderMock = Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(areaManager);
            SearchRequestDTO requestDTO = TestDataProvider.getSearchRequestDTO();

            assertThrows(ForbiddenException.class, () -> healthFacilityService.deleteHealthFacility(requestDTO));
            verify(healthFacilityRepository, never()).findByIdAndTenantIdAndIsDeletedAndIsActive(any(), any(), anyBoolean(), anyBoolean());
            verify(healthFacilityRepository, never()).save(any());
        }
    }

    @Test
    void activateHealthFacilityThrowsForbiddenForAreaManager() {
        UserContextDTO areaManager = areaManagerContext();
        try (MockedStatic<UserContextHolder> userContextHolderMock = Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(areaManager);
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(1L);

            assertThrows(ForbiddenException.class, () -> healthFacilityService.activateHealthFacility(request));
            verify(healthFacilityTransactionalService, never()).activateHealthFacility(any());
        }
    }

    @Test
    void deactivateHealthFacilityThrowsForbiddenForAreaManager() {
        UserContextDTO areaManager = areaManagerContext();
        try (MockedStatic<UserContextHolder> userContextHolderMock = Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(areaManager);
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(1L);

            assertThrows(ForbiddenException.class, () -> healthFacilityService.deactivateHealthFacility(request));
            verify(healthFacilityTransactionalService, never()).deactivateHealthFacility(any());
        }
    }


    // ---- UHIS-3796: a District-scoped caller (DSO, HO, DM) can create and update facilities only in scope ----

    @Test
    void createHealthFacility_locationOutsideScope_isForbiddenAndNothingIsSaved() {
        TestDataProvider.init();
        try {
            TestDataProvider.getStaticMock();
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
            org.mockito.Mockito.doThrow(new ForbiddenException(1001)).when(geoScopeService)
                    .assertDistrictAndChiefdomAccessible(any(), any());

            assertThrows(ForbiddenException.class, () -> healthFacilityService.createHealthFacility(requestDTO));
            verify(healthFacilityRepository, never()).save(any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void createHealthFacility_linkedUnionOutsideScope_isForbiddenAndNothingIsSaved() {
        TestDataProvider.init();
        try {
            TestDataProvider.getStaticMock();
            HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
            requestDTO.setLinkedVillageIds(List.of(7L));
            org.mockito.Mockito.doThrow(new ForbiddenException(1001)).when(geoScopeService)
                    .assertVillagesAccessible(List.of(7L));

            assertThrows(ForbiddenException.class, () -> healthFacilityService.createHealthFacility(requestDTO));
            verify(healthFacilityRepository, never()).save(any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void updateHealthFacility_linkedUnionOutsideScope_isForbiddenAndNothingIsSaved() {
        HealthFacilityRequestDTO requestDTO = TestDataProvider.getHealthFacilityRequestDTO();
        requestDTO.setLinkedVillageIds(List.of(7L));
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(requestDTO.getId(),
                    requestDTO.getTenantId(), false, true)).thenReturn(healthFacility);
            org.mockito.Mockito.doThrow(new ForbiddenException(1001)).when(geoScopeService)
                    .assertVillagesAccessible(List.of(7L));

            assertThrows(ForbiddenException.class, () -> healthFacilityService.updateHealthFacility(requestDTO));
            verify(healthFacilityRepository, never()).save(any());
            verify(fhirServiceApiInterface, never()).updateOrganization(any(), any(), any(), any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    // ---- UHIS-3796: activate/deactivate check the facility's scope before user-service changes its users ----

    @Test
    void deactivateHealthFacility_facilityOutsideScope_isForbiddenBeforeUsersAreChanged() {
        TestDataProvider.init();
        try {
            TestDataProvider.getHealthFacilityStaticMock();
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(1L);
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 1L, false, true))
                .thenReturn(healthFacility);
            org.mockito.Mockito.doThrow(new ForbiddenException(1001)).when(geoScopeService)
                .assertHealthFacilityAccessible(healthFacility);

            assertThrows(ForbiddenException.class, () -> healthFacilityService.deactivateHealthFacility(request));
            verify(userServiceApiInterface, never()).deactivateHealthFacilityUser(any(), any(), any(), any());
            verify(healthFacilityTransactionalService, never()).deactivateHealthFacility(any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void activateHealthFacility_facilityOutsideScope_isForbiddenBeforeUsersAreChanged() {
        TestDataProvider.init();
        try {
            TestDataProvider.getHealthFacilityStaticMock();
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(1L);
            HealthFacility healthFacility = TestDataProvider.getHealthFacility();
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 1L, false, false))
                .thenReturn(healthFacility);
            org.mockito.Mockito.doThrow(new ForbiddenException(1001)).when(geoScopeService)
                .assertHealthFacilityAccessible(healthFacility);

            assertThrows(ForbiddenException.class, () -> healthFacilityService.activateHealthFacility(request));
            verify(userServiceApiInterface, never()).activateHealthFacilityUser(any(), any(), any(), any());
            verify(healthFacilityTransactionalService, never()).activateHealthFacility(any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void deactivateHealthFacility_unknownFacility_isNotFoundAndUserServiceIsNotCalled() {
        TestDataProvider.init();
        try {
            TestDataProvider.getHealthFacilityStaticMock();
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(2L);
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 2L, false, true))
                .thenReturn(null);

            assertThrows(DataNotFoundException.class, () -> healthFacilityService.deactivateHealthFacility(request));
            verify(userServiceApiInterface, never()).deactivateHealthFacilityUser(any(), any(), any(), any());
            verify(healthFacilityTransactionalService, never()).deactivateHealthFacility(any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void activateHealthFacility_unknownFacility_isNotFoundAndUserServiceIsNotCalled() {
        TestDataProvider.init();
        try {
            TestDataProvider.getHealthFacilityStaticMock();
            SearchRequestDTO request = new SearchRequestDTO();
            request.setId(1L);
            request.setTenantId(2L);
            when(healthFacilityRepository.findByIdAndTenantIdAndIsDeletedAndIsActive(1L, 2L, false, false))
                .thenReturn(null);

            assertThrows(DataNotFoundException.class, () -> healthFacilityService.activateHealthFacility(request));
            verify(userServiceApiInterface, never()).activateHealthFacilityUser(any(), any(), any(), any());
            verify(healthFacilityTransactionalService, never()).activateHealthFacility(any());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getHealthFacilityById_facilityOutsideScope_isForbidden() {
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        when(healthFacilityRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(healthFacility);
        org.mockito.Mockito.doThrow(new ForbiddenException(1001)).when(geoScopeService)
            .assertHealthFacilityAccessible(healthFacility);

        assertThrows(ForbiddenException.class, () -> healthFacilityService.getHealthFacilityById(1L));
    }
}

package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.Assert.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.repository.ClinicalWorkflowRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.ClinicalWorkflowServiceImpl;
import com.mdtlabs.coreplatform.adminservice.util.ConfigVersionService;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.adminservice.util.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;

@ExtendWith(MockitoExtension.class)
class ClinicalWorkflowServiceTest {

    @InjectMocks
    private ClinicalWorkflowServiceImpl clinicalWorkflowService;

    @Mock
    private ClinicalWorkflowRepository clinicalWorkflowRepository;

    @Mock
    private ConfigVersionService configVersionService;

    @Test
    void testCreateClinicalWorkflow() {
        ClinicalWorkflow clinicalWorkflow = TestDataProvider.getClinicalWorkflow();
        clinicalWorkflow.setCountryId(TestConstants.ONE);
        when(clinicalWorkflowRepository
                .existsByNameIgnoreCaseAndCountryIdAndIsDeletedFalseAndIsActiveTrue(clinicalWorkflow.getName(),
                clinicalWorkflow.getCountryId())).thenReturn(Boolean.FALSE);
        when(clinicalWorkflowRepository.save(clinicalWorkflow)).thenReturn(clinicalWorkflow);
        ClinicalWorkflow actualClinicalWorkflow = clinicalWorkflowService.createWorkflow(clinicalWorkflow);
        assertEquals(clinicalWorkflow.getName(), actualClinicalWorkflow.getName());

        when(clinicalWorkflowRepository
                .existsByNameIgnoreCaseAndCountryIdAndIsDeletedFalseAndIsActiveTrue(clinicalWorkflow.getName(),
                clinicalWorkflow.getCountryId())).thenReturn(true);
        assertThrows(DataConflictException.class, () -> clinicalWorkflowService.createWorkflow(clinicalWorkflow));
    }

    @Test
    void testGetDistrictsInvalidSearch() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        searchRequestDTO.setTenantId(TestConstants.ONE);
        searchRequestDTO.setCountryId(TestConstants.ONE);

        //when
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //then
        ResponseListDTO actualDistrictWorkflows = clinicalWorkflowService.getWorkflows(searchRequestDTO);
        TestDataProvider.cleanUp();
        assertEquals(Constants.ZERO, actualDistrictWorkflows.getTotalCount());
        assertNotNull(actualDistrictWorkflows);
        assertNull(actualDistrictWorkflows.getData());
    }

    @Test
    void testUpdateDistrictWorkflow() {
        asUser(false, "HEALTH_FACILITY_ADMIN");
        //given
        ClinicalWorkflow clinicalWorkflow = TestDataProvider.getClinicalWorkflow();
        clinicalWorkflow.setId(TestConstants.ONE);

        //when
        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(clinicalWorkflow.getId())).thenReturn(clinicalWorkflow);
        when(clinicalWorkflowRepository.save(clinicalWorkflow)).thenReturn(clinicalWorkflow);
        clinicalWorkflow.setViewScreens(Collections.emptyList());

        //then
        ClinicalWorkflow actualDistrictWorkflow = clinicalWorkflowService.updateWorkflow(clinicalWorkflow);
        assertEquals(clinicalWorkflow.getId(), actualDistrictWorkflow.getId());
    }

    private static ClinicalWorkflow stored() {
        ClinicalWorkflow stored = TestDataProvider.getClinicalWorkflow();
        stored.setId(TestConstants.ONE);
        stored.setViewScreens(List.of("a"));
        stored.setConditions(List.of(Map.of("moduleType", "assessment", "minAge", 0, "maxAge", 60)));
        return stored;
    }

    private static ClinicalWorkflow request(List<Map<String, Object>> conditions) {
        ClinicalWorkflow request = new ClinicalWorkflow();
        request.setId(TestConstants.ONE);
        request.setConditions(conditions);
        return request;
    }

    private static void asUser(boolean superUser, String... roles) {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(superUser);
        user.setRoles(java.util.Arrays.stream(roles).map(name -> {
            Role role = new Role();
            role.setName(name);
            return role;
        }).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new)));
        UserContextHolder.setUserDto(user);
    }

    @org.junit.jupiter.api.AfterEach
    void clearUser() {
        UserContextHolder.clear();
    }

    // ---- UHIS-3822: while the Workflow Builder is on, it owns the ages of the workflows it manages

    private static final Map<String, Object> CHILD_MALE = Map.of("moduleType", "assessment", "subModule", "childhoodVisit",
            "gender", "male", "minAge", 0, "maxAge", 25);
    private static final Map<String, Object> ADULT = Map.of("moduleType", "assessment", "gender", "female", "minAge", 168, "maxAge", 661);

    private ClinicalWorkflow rmnch() {
        ClinicalWorkflow stored = stored();
        stored.setName("RMNCH");
        stored.setWorkflowName("rmnch");
        stored.setConditions(List.of(CHILD_MALE, ADULT));
        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(stored);
        return stored;
    }

    private void builder(boolean on) {
        org.springframework.test.util.ReflectionTestUtils.setField(clinicalWorkflowService, "workflowBuilderEnabled", on);
    }

    @Test
    void whileTheBuilderIsOnTheAgesItManagesAreRefusedHere() {
        asUser(true);
        builder(true);
        ClinicalWorkflow stored = rmnch();
        Map<String, Object> older = new java.util.HashMap<>(ADULT);
        older.put("minAge", 180);

        var withOlder = request(List.of(CHILD_MALE, older));
        BadRequestException refused = assertThrows(BadRequestException.class,
                () -> clinicalWorkflowService.updateWorkflow(withOlder));

        assertTrue(refused.getMessage() == null || !refused.getMessage().isEmpty());
        assertEquals(List.of(CHILD_MALE, ADULT), stored.getConditions(), "nothing is saved");
        verifyNoInteractions(configVersionService);
    }

    @Test
    void whileTheBuilderIsOnRowsItDoesNotManageCanStillBeChangedHere() {
        asUser(true);
        builder(true);
        ClinicalWorkflow stored = rmnch();
        when(clinicalWorkflowRepository.save(stored)).thenReturn(stored);
        Map<String, Object> child = new java.util.HashMap<>(CHILD_MALE);
        child.put("maxAge", 30);
        Map<String, Object> sameAdultAsLong = new java.util.HashMap<>(ADULT);
        sameAdultAsLong.put("minAge", 168L);

        clinicalWorkflowService.updateWorkflow(request(List.of(child, sameAdultAsLong)));

        assertEquals(30, stored.getConditions().get(0).get("maxAge"));
        verify(configVersionService).bump();
    }

    @Test
    void addingOrRemovingAManagedRowIsRefusedToo() {
        asUser(true);
        builder(true);
        rmnch();

        var childOnly = request(List.of(CHILD_MALE));
        assertThrows(BadRequestException.class, () -> clinicalWorkflowService.updateWorkflow(childOnly));
    }

    @Test
    void withTheBuilderOffOrForAnotherWorkflowAgesAreSavedAsBefore() {
        asUser(true);
        builder(false);
        ClinicalWorkflow stored = rmnch();
        when(clinicalWorkflowRepository.save(stored)).thenReturn(stored);
        Map<String, Object> older = new java.util.HashMap<>(ADULT);
        older.put("minAge", 180);

        clinicalWorkflowService.updateWorkflow(request(List.of(CHILD_MALE, older)));
        assertEquals(180, stored.getConditions().get(1).get("minAge"));

        builder(true);
        stored.setWorkflowName("customised_workflow");
        older.put("minAge", 192);
        clinicalWorkflowService.updateWorkflow(request(List.of(CHILD_MALE, older)));
        assertEquals(192, stored.getConditions().get(1).get("minAge"));
    }

    @Test
    void conditionsChangeIsSavedAndBumpsTheVersion() {
        asUser(false, "SUPER_ADMIN");
        ClinicalWorkflow stored = stored();
        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(stored);
        when(clinicalWorkflowRepository.save(stored)).thenReturn(stored);
        List<Map<String, Object>> edited = List.of(Map.of("moduleType", "assessment", "minAge", 0, "maxAge", 120));

        clinicalWorkflowService.updateWorkflow(request(edited));

        assertEquals(edited, stored.getConditions());
        assertEquals(List.of("a"), stored.getViewScreens(), "view screens are untouched when not sent");
        verify(configVersionService).bump();
    }

    @Test
    void identicalConditionsDoNotBump() {
        asUser(true);
        ClinicalWorkflow stored = stored();
        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(stored);
        when(clinicalWorkflowRepository.save(stored)).thenReturn(stored);

        clinicalWorkflowService.updateWorkflow(request(List.of(Map.of("moduleType", "assessment", "minAge", 0, "maxAge", 60))));

        verifyNoInteractions(configVersionService);
    }

    @Test
    void invalidConditionsAreNotSaved() {
        asUser(true);
        List<Map<String, Object>> overlapping = List.of(
                Map.of("moduleType", "assessment", "gender", "male", "minAge", 0, "maxAge", 24),
                Map.of("moduleType", "assessment", "gender", "male", "minAge", 12, "maxAge", 60));

        var overlap = request(overlapping);
        assertThrows(BadRequestException.class, () -> clinicalWorkflowService.updateWorkflow(overlap));

        verifyNoInteractions(clinicalWorkflowRepository, configVersionService);
    }

    @Test
    void onlySuperAdminOrSuperUserMayChangeConditions() {
        asUser(false, "SHASTIYA_KORMI");
        var empty = request(List.of());
        assertThrows(ForbiddenException.class, () -> clinicalWorkflowService.updateWorkflow(empty));

        verifyNoInteractions(clinicalWorkflowRepository, configVersionService);
    }

    @Test
    void viewScreensOnlyUpdateNeedsNoAdminRole() {
        asUser(false, "HEALTH_FACILITY_ADMIN");
        ClinicalWorkflow stored = stored();
        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(stored);
        when(clinicalWorkflowRepository.save(stored)).thenReturn(stored);
        ClinicalWorkflow request = request(null);
        request.setViewScreens(List.of("b"));

        clinicalWorkflowService.updateWorkflow(request);

        assertEquals(List.of("b"), stored.getViewScreens());
        verify(configVersionService).bump();
    }

    @Test
    void testRemoveDistrictWorkflowById() {
        //given
        long id = TestConstants.ONE;
        ClinicalWorkflow accountWorkflow = TestDataProvider.getClinicalWorkflow();

        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id)).thenReturn(null);
        assertThrows(DataNotFoundException.class, () -> clinicalWorkflowService.removeWorkflowById(id));

        //when
        when(clinicalWorkflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id)).thenReturn(accountWorkflow);
        when(clinicalWorkflowRepository.save(accountWorkflow)).thenReturn(accountWorkflow);

        //then
        boolean isRemoved = clinicalWorkflowService.removeWorkflowById(id);
        assertTrue(isRemoved);

    }

    @Test
    void whileTheBuilderIsOnNoWorkflowIsAddedOrRemoved() {
        builder(true);

        var workflow = TestDataProvider.getClinicalWorkflow();
        assertThrows(ForbiddenException.class, () -> clinicalWorkflowService.createWorkflow(workflow));
        assertThrows(ForbiddenException.class, () -> clinicalWorkflowService.removeWorkflowById(TestConstants.ONE));

        verifyNoInteractions(clinicalWorkflowRepository, configVersionService);
    }

    @Test
    void testGetAllDistrictWorkFlows() {
        //given
        List<Long> ids = List.of(1l);
        List<ClinicalWorkflow> clinicalWorkflows = List.of(TestDataProvider.getClinicalWorkflow());
        
        clinicalWorkflows.get(0).setId(1l);

        //when
        when(clinicalWorkflowRepository.findByModuleTypeAndIdNotIn(Constants.CLINICAL, ids)).thenReturn(clinicalWorkflows);

        //then
        List<ClinicalWorkflow> actualClinicalWorkflows = clinicalWorkflowService.getAllWorkflows(ids);
        assertNotNull(actualClinicalWorkflows);
        assertEquals(clinicalWorkflows.size(), actualClinicalWorkflows.size());
        assertEquals(TestConstants.ONE, actualClinicalWorkflows.get(0).getId());
    }

    @Test
    void throwDataNotAcceptableException() {
        //given
        SearchRequestDTO searchRequestDTO = TestDataProvider.getSearchRequestDTO();
        searchRequestDTO.setCountryId(0l);
        ClinicalWorkflow clinicalWorkflow = null;
        Long id = 0L;
        assertThrows(BadRequestException.class, () -> clinicalWorkflowService.updateWorkflow(clinicalWorkflow));
        assertThrows(DataNotAcceptableException.class, () -> clinicalWorkflowService.removeWorkflowById(id));
        assertThrows(DataNotAcceptableException.class, () -> clinicalWorkflowService.getWorkflows(searchRequestDTO));
    }

    @Test
    void getWorkflowsByIds() {
        List<Long> workflowIds = List.of(1l);
        List<ClinicalWorkflow> clinicalWorkflows = List.of(TestDataProvider.getClinicalWorkflow());

        when(clinicalWorkflowRepository.findByIdInAndIsDeletedFalseAndIsActiveTrue(workflowIds)).thenReturn(clinicalWorkflows);

        List<ClinicalWorkflow> response = clinicalWorkflowService.getWorkflowsByIds(workflowIds);
        assertNotNull(response);
     }

    @Test
    void getAllWorkflows() {
        //given
        List<ClinicalWorkflow> clinicalWorkflows = List.of(TestDataProvider.getClinicalWorkflow());

        //when
        when(clinicalWorkflowRepository.findByModuleTypeAndIsDeletedFalseAndIsActiveTrue(Constants.CLINICAL)).thenReturn(clinicalWorkflows);

        //then
        clinicalWorkflowService.getAllWorkflows();
        Assertions.assertNotNull(clinicalWorkflows);
    }
    
}

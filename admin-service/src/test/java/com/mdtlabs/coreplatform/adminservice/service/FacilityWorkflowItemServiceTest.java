package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.adminservice.model.dto.WorkflowItemDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityWorkflowItem;
import com.mdtlabs.coreplatform.adminservice.model.entity.WorkflowManifest;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityWorkflowItemRepository;
import com.mdtlabs.coreplatform.adminservice.repository.WorkflowManifestRepository;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

/** UHIS-3825: KPIs and service recipients on or off per facility. */
class FacilityWorkflowItemServiceTest {

    private static final Long FACILITY = 5L;
    private static final Long RMNCH = 4L;
    private static final Long NCD = 21L;

    private final WorkflowManifestRepository manifests = mock(WorkflowManifestRepository.class);
    private final HealthFacilityWorkflowItemRepository rows = mock(HealthFacilityWorkflowItemRepository.class);
    private final FacilityWorkflowItemService service = new FacilityWorkflowItemService(manifests, rows, true);

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        UserContextHolder.setUserDto(user);
        List<WorkflowManifest> stored = List.of(manifest(RMNCH, item("rmnch.kpi.anc", "KPI"), item("rmnch.kpi.pnc", "KPI")),
                manifest(NCD, item("ncd.service", "SERVICE"), tele("ncd.telesupport.overdue"), tele("ncd.telesupport.ltf")));
        when(manifests.findByIsDeletedFalseAndIsActiveTrueOrderByClinicalWorkflowId()).thenReturn(stored);
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static Map<String, Object> item(String key, String type) {
        return Map.of("key", key, "type", type, "name", "Name of " + key, "ids", List.of("x"));
    }

    /** A tele support item that needs the NCD service recipient (PRD UC-09 step 6). */
    private static Map<String, Object> tele(String key) {
        return Map.of("key", key, "type", "TELE_SUPPORT", "name", "Name of " + key, "ids", List.of("x"),
                "dependsOn", "ncd.service");
    }

    @SafeVarargs
    private static WorkflowManifest manifest(Long workflowId, Map<String, Object>... items) {
        WorkflowManifest row = new WorkflowManifest();
        row.setClinicalWorkflowId(workflowId);
        try {
            row.setManifest(new tools.jackson.databind.ObjectMapper()
                    .writeValueAsString(Map.of("slug", "s", "linkedItems", List.of(items))));
        } catch (tools.jackson.core.JacksonException e) {
            throw new IllegalStateException(e);
        }
        return row;
    }

    private void stored(String... keys) {
        HealthFacilityWorkflowItem row = new HealthFacilityWorkflowItem();
        row.setHealthFacilityId(FACILITY);
        row.setUnselectedItems(List.of(keys));
        when(rows.findByHealthFacilityId(FACILITY)).thenReturn(row);
    }

    @Test
    void aFacilityWithoutARowHasEverythingOn() {
        List<WorkflowItemDTO> items = service.itemsOf(FACILITY);

        assertEquals(List.of("rmnch.kpi.anc", "rmnch.kpi.pnc", "ncd.service", "ncd.telesupport.overdue",
                "ncd.telesupport.ltf"), items.stream().map(WorkflowItemDTO::key).toList());
        assertTrue(items.stream().allMatch(WorkflowItemDTO::selected));
    }

    @Test
    void aNewFacilityGetsEveryItemCheckedWithoutReadingAnyFacilityRow() {
        List<WorkflowItemDTO> items = service.newFacilityItems();

        assertEquals(List.of("rmnch.kpi.anc", "rmnch.kpi.pnc", "ncd.service", "ncd.telesupport.overdue",
                "ncd.telesupport.ltf"), items.stream().map(WorkflowItemDTO::key).toList());
        assertTrue(items.stream().allMatch(WorkflowItemDTO::selected));
        verifyNoInteractions(rows);
    }

    @Test
    void aNewFacilityStoresItsUncheckedItemAndATeleItemWhoseServiceIsOffIsNotKept() {
        when(rows.findByHealthFacilityId(FACILITY)).thenReturn(null);

        assertTrue(service.save(FACILITY, List.of("rmnch.kpi.pnc", "ncd.service", "ncd.telesupport.overdue"),
                Set.of(RMNCH, NCD)));

        ArgumentCaptor<HealthFacilityWorkflowItem> saved = ArgumentCaptor.forClass(HealthFacilityWorkflowItem.class);
        verify(rows).save(saved.capture());
        assertEquals(FACILITY, saved.getValue().getHealthFacilityId());
        assertEquals(List.of("rmnch.kpi.pnc", "ncd.service"), saved.getValue().getUnselectedItems());
    }

    @Test
    void anUncheckedItemIsReadBackAsOff() {
        stored("rmnch.kpi.pnc");

        assertEquals(List.of("rmnch.kpi.pnc"),
                service.itemsOf(FACILITY).stream().filter(i -> !i.selected()).map(WorkflowItemDTO::key).toList());
    }

    @Test
    void savingKeepsOnlyItemsOfWorkflowsThatAreOn() {
        assertTrue(service.save(FACILITY, List.of("rmnch.kpi.pnc", "ncd.service"), Set.of(RMNCH)));

        ArgumentCaptor<HealthFacilityWorkflowItem> saved = ArgumentCaptor.forClass(HealthFacilityWorkflowItem.class);
        verify(rows).save(saved.capture());
        assertEquals(FACILITY, saved.getValue().getHealthFacilityId());
        assertEquals(List.of("rmnch.kpi.pnc"), saved.getValue().getUnselectedItems());
    }

    @Test
    void anItemSaysWhichItemItNeeds() {
        List<WorkflowItemDTO> items = service.itemsOf(FACILITY);

        assertEquals("ncd.service", items.stream().filter(i -> i.key().equals("ncd.telesupport.ltf")).findFirst()
                .orElseThrow().dependsOn());
        assertEquals(null, items.get(0).dependsOn());
    }

    @Test
    void itemsWhoseParentIsUncheckedAreNotKeptSoTheyComeBackWithIt() {
        assertTrue(service.save(FACILITY, List.of("ncd.service", "ncd.telesupport.overdue"), Set.of(RMNCH, NCD)));

        ArgumentCaptor<HealthFacilityWorkflowItem> saved = ArgumentCaptor.forClass(HealthFacilityWorkflowItem.class);
        verify(rows).save(saved.capture());
        assertEquals(List.of("ncd.service"), saved.getValue().getUnselectedItems());
    }

    @Test
    void anItemCanBeUncheckedOnItsOwnWhileItsParentIsOn() {
        assertTrue(service.save(FACILITY, List.of("ncd.telesupport.ltf"), Set.of(NCD)));

        ArgumentCaptor<HealthFacilityWorkflowItem> saved = ArgumentCaptor.forClass(HealthFacilityWorkflowItem.class);
        verify(rows).save(saved.capture());
        assertEquals(List.of("ncd.telesupport.ltf"), saved.getValue().getUnselectedItems());
    }

    @Test
    void turningTheWorkflowOffForgetsItsUncheckedItems() {
        stored("rmnch.kpi.pnc", "ncd.service");

        assertTrue(service.save(FACILITY, null, Set.of(NCD)));

        ArgumentCaptor<HealthFacilityWorkflowItem> saved = ArgumentCaptor.forClass(HealthFacilityWorkflowItem.class);
        verify(rows).save(saved.capture());
        assertEquals(List.of("ncd.service"), saved.getValue().getUnselectedItems());
    }

    @Test
    void anOlderPageThatSendsNothingChangesNothing() {
        stored("rmnch.kpi.pnc");

        assertFalse(service.save(FACILITY, null, Set.of(RMNCH, NCD)));
        verify(rows, never()).save(any());
    }

    @Test
    void savingTheSameChoiceAgainChangesNothing() {
        stored("rmnch.kpi.pnc");

        assertFalse(service.save(FACILITY, List.of("rmnch.kpi.pnc"), Set.of(RMNCH)));
        verify(rows, never()).save(any());
    }

    @Test
    void checkingEverythingAgainEmptiesTheRow() {
        stored("rmnch.kpi.pnc");

        assertTrue(service.save(FACILITY, List.of(), Set.of(RMNCH)));
    }

    @Test
    void noWorkflowOrAnUnknownItemIsRefused() {
        // own codes, not 20004 ("ID and Tenant ID should not be empty."), so the admin sees the right message
        List<String> none = List.of();
        List<Long> noWorkflows = List.of();
        List<String> unknown = List.of("nope");
        List<Long> rmnch = List.of(RMNCH);
        assertEquals(1321, assertThrows(BadRequestException.class, () -> service.validate(none, noWorkflows)).getCode());
        assertEquals(1321, assertThrows(BadRequestException.class, () -> service.validate(none, null)).getCode());
        assertEquals(1322, assertThrows(BadRequestException.class, () -> service.validate(unknown, rmnch)).getCode());
        service.validate(List.of("rmnch.kpi.anc"), List.of(RMNCH));
        service.validate(null, List.of());
    }

    @Test
    void withTheBuilderOffNothingIsReadOrSaved() {
        WorkflowManifestRepository noManifests = mock(WorkflowManifestRepository.class);
        HealthFacilityWorkflowItemRepository noRows = mock(HealthFacilityWorkflowItemRepository.class);
        FacilityWorkflowItemService off = new FacilityWorkflowItemService(noManifests, noRows, false);

        assertNull(off.itemsOf(FACILITY));
        assertNull(off.newFacilityItems());
        off.validate(List.of("nope"), List.of());
        assertFalse(off.save(FACILITY, List.of("rmnch.kpi.anc"), Set.of(RMNCH)));
        verifyNoInteractions(noManifests, noRows);
    }

    @Test
    void aManifestWithoutReadableLinkedItemsHasNoItems() {
        assertEquals(List.of(), FacilityWorkflowItemService.linkedItemsOf(null));
        assertEquals(List.of(), FacilityWorkflowItemService.linkedItemsOf(" "));
        assertEquals(List.of(), FacilityWorkflowItemService.linkedItemsOf("not json"));
        assertEquals(List.of(), FacilityWorkflowItemService.linkedItemsOf("{\"slug\": \"s\"}"));
        assertEquals(List.of(), FacilityWorkflowItemService.linkedItemsOf("{\"linkedItems\": \"a\"}"));
        assertEquals(List.of(Map.of("key", "a")),
                FacilityWorkflowItemService.linkedItemsOf("{\"linkedItems\": [{\"key\": \"a\"}, \"b\", 3]}"));
    }
}

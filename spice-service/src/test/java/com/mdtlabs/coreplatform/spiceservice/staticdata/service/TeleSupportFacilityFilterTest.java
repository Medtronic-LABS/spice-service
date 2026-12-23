package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.common.model.HealthFacilityWorkflowItem;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.HealthFacilityWorkflowItemRepository;

/** PRD UC-09: which follow-up lists tele support covers, and what it needs, come from the manifest. */
class TeleSupportFacilityFilterTest {

    private final ClinicalWorkflowManifestRepository manifests = mock(ClinicalWorkflowManifestRepository.class);
    private final HealthFacilityWorkflowItemRepository items = mock(HealthFacilityWorkflowItemRepository.class);

    private TeleSupportFacilityFilter filter(boolean builderOn) {
        ClinicalWorkflowManifest ncd = new ClinicalWorkflowManifest();
        ncd.setClinicalWorkflowId(21L);
        ncd.setManifest(Map.of("linkedItems", List.of(
                Map.of("key", "ncd.service", "type", "SERVICE", "ids", List.of("NCD_SERVICES")),
                Map.of("key", "ncd.telesupport.overdue", "type", "TELE_SUPPORT", "ids", List.of("OVERDUE"),
                        "dependsOn", "ncd.service"),
                Map.of("key", "ncd.telesupport.ltf", "type", "TELE_SUPPORT", "ids", List.of("LTF")))));
        ClinicalWorkflowManifest none = new ClinicalWorkflowManifest();
        when(manifests.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(ncd, none));
        return new TeleSupportFacilityFilter(manifests, items, new WorkflowBuilderFeature(builderOn));
    }

    /** Facility 1 has NCD (21) on and these items unchecked. */
    private void facility(Set<Long> workflowsOn, String... unselected) {
        HealthFacilityWorkflowItem row = new HealthFacilityWorkflowItem();
        row.setHealthFacilityId(1L);
        row.setUnselectedItems(List.of(unselected));
        when(items.findByHealthFacilityId(1L)).thenReturn(row);
        when(items.findWorkflowIdsOfFacility(1L)).thenReturn(workflowsOn);
    }

    @Test
    void theListsAnItemCoversAndWhatItNeedsComeFromTheManifest() {
        TeleSupportFacilityFilter filter = filter(true);

        Assertions.assertEquals(List.of(new TeleSupportFacilityFilter.Item("ncd.telesupport.overdue", 21L, "ncd.service")),
                filter.itemsCovering("OVERDUE"));
        Assertions.assertEquals(List.of(new TeleSupportFacilityFilter.Item("ncd.telesupport.ltf", 21L, null)),
                filter.itemsCovering("ltf"));
        Assertions.assertEquals(List.of(), filter.itemsCovering("SCREENED"));
        Assertions.assertEquals(List.of(), filter.itemsCovering("NCD_SERVICES"));
        Assertions.assertEquals(List.of(), filter.itemsCovering(null));
    }

    @Test
    void aListIsOnWhenItsItemTheItemItNeedsAndItsWorkflowAreOn() {
        TeleSupportFacilityFilter filter = filter(true);
        facility(Set.of(21L));

        Assertions.assertFalse(filter.isListOff(filter.itemsCovering("OVERDUE"), 1L));
    }

    @Test
    void aListIsOffWhenItsItemIsUnchecked() {
        TeleSupportFacilityFilter filter = filter(true);
        facility(Set.of(21L), "ncd.telesupport.overdue");

        Assertions.assertTrue(filter.isListOff(filter.itemsCovering("OVERDUE"), 1L));
        Assertions.assertFalse(filter.isListOff(filter.itemsCovering("LTF"), 1L));
    }

    @Test
    void aListIsOffWhenTheItemItNeedsIsUnchecked() {
        TeleSupportFacilityFilter filter = filter(true);
        facility(Set.of(21L), "ncd.service");

        Assertions.assertTrue(filter.isListOff(filter.itemsCovering("OVERDUE"), 1L));
        Assertions.assertFalse(filter.isListOff(filter.itemsCovering("LTF"), 1L), "LTF needs nothing");
    }

    @Test
    void aListIsOffWhenItsWorkflowIsOffAtTheFacility() {
        TeleSupportFacilityFilter filter = filter(true);
        facility(Set.of(4L));

        Assertions.assertTrue(filter.isListOff(filter.itemsCovering("OVERDUE"), 1L));
        Assertions.assertTrue(filter.isListOff(filter.itemsCovering("LTF"), 1L));
    }

    @Test
    void aFacilityWithNothingStoredHasEveryListOnWhileItsWorkflowIsOn() {
        TeleSupportFacilityFilter filter = filter(true);
        when(items.findByHealthFacilityId(1L)).thenReturn(null);
        when(items.findWorkflowIdsOfFacility(1L)).thenReturn(Set.of(21L));

        Assertions.assertFalse(filter.isListOff(filter.itemsCovering("OVERDUE"), 1L));
        Assertions.assertFalse(filter.isListOff(List.of(), 1L));
    }

    @Test
    void withTheBuilderOffNothingIsReadOrHidden() {
        TeleSupportFacilityFilter filter = filter(false);

        Assertions.assertEquals(List.of(), filter.itemsCovering("OVERDUE"));
        Assertions.assertFalse(filter.isListOff(filter.itemsCovering("OVERDUE"), 1L));
        verify(manifests, never()).findByIsDeletedFalseAndIsActiveTrue();
        verify(items, never()).findByHealthFacilityId(any());
    }
}

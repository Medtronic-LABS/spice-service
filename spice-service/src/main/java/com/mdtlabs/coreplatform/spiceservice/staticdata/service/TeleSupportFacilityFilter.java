package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.common.model.HealthFacilityWorkflowItem;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.HealthFacilityWorkflowItemRepository;

/**
 * PRD UC-09: tele support on or off per health facility. A workflow manifest lists its tele support items in
 * {@code linkedItems} with type {@code TELE_SUPPORT}; an item's {@code ids} are the follow-up list types it covers (for
 * example OVERDUE, MISSED_VISIT, LTF, REFERRED), and its optional {@code dependsOn} names the item it needs (NCD's tele
 * support needs the NCD service recipient). A list is off for the users of a facility when no item covering it is
 * active there; an item is active when it is checked, the item it depends on is checked, and its workflow is on at the
 * facility (PRD UC-09 rule 1). The choice is about the facility's users, not about which patients a list holds.
 * All of it is configuration: a list, an item or a dependency is added in the manifest, without code. Part of the
 * Workflow Builder: while {@code config.version.enabled} is off nothing is hidden and nothing is read.
 */
@Component
public class TeleSupportFacilityFilter {

    static final String TELE_SUPPORT = "TELE_SUPPORT";
    private static final String LINKED_ITEMS = "linkedItems";

    /** A tele support item: its key, the workflow it follows and the item it needs (null for none). */
    public record Item(String key, Long workflowId, String dependsOn) {
    }

    private final ClinicalWorkflowManifestRepository manifestRepository;
    private final HealthFacilityWorkflowItemRepository itemRepository;
    private final WorkflowBuilderFeature workflowBuilder;

    public TeleSupportFacilityFilter(ClinicalWorkflowManifestRepository manifestRepository,
                                     HealthFacilityWorkflowItemRepository itemRepository,
                                     WorkflowBuilderFeature workflowBuilder) {
        this.manifestRepository = manifestRepository;
        this.itemRepository = itemRepository;
        this.workflowBuilder = workflowBuilder;
    }

    /** The tele support items that cover this follow-up list type; empty when none does or the switch is off. */
    public List<Item> itemsCovering(String followUpType) {
        List<Item> items = new ArrayList<>();
        if (!workflowBuilder.isEnabled() || Objects.isNull(followUpType)) {
            return items;
        }
        for (ClinicalWorkflowManifest row : manifestRepository.findByIsDeletedFalseAndIsActiveTrue()) {
            if (Objects.nonNull(row.getManifest()) && row.getManifest().get(LINKED_ITEMS) instanceof List<?> linked) {
                addCovering(items, linked, row.getClinicalWorkflowId(), followUpType);
            }
        }
        return items;
    }

    /** Adds the manifest's tele support items whose ids include the follow-up list type. */
    private static void addCovering(List<Item> items, List<?> linked, Long workflowId, String followUpType) {
        for (Object entry : linked) {
            if (entry instanceof Map<?, ?> item && TELE_SUPPORT.equals(item.get("type"))
                    && item.get("ids") instanceof List<?> ids
                    && ids.stream().anyMatch(id -> followUpType.equalsIgnoreCase(String.valueOf(id)))) {
                items.add(new Item(String.valueOf(item.get("key")), workflowId,
                        item.get("dependsOn") instanceof String d && !d.isBlank() ? d : null));
            }
        }
    }

    /** True when none of the items is active at the facility, so its users get the list empty. */
    public boolean isListOff(List<Item> items, Long healthFacilityId) {
        if (Objects.isNull(items) || items.isEmpty() || Objects.isNull(healthFacilityId)) {
            return false;
        }
        HealthFacilityWorkflowItem row = itemRepository.findByHealthFacilityId(healthFacilityId);
        Set<String> unselected = Objects.isNull(row) || Objects.isNull(row.getUnselectedItems())
                ? Set.of() : new HashSet<>(row.getUnselectedItems());
        Set<Long> workflowsOn = itemRepository.findWorkflowIdsOfFacility(healthFacilityId);
        return items.stream().noneMatch(item -> !unselected.contains(item.key())
                && (Objects.isNull(item.dependsOn()) || !unselected.contains(item.dependsOn()))
                && (Objects.isNull(item.workflowId()) || workflowsOn.contains(item.workflowId())));
    }
}

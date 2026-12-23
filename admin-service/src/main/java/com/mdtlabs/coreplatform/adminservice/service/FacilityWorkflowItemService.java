package com.mdtlabs.coreplatform.adminservice.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

import com.mdtlabs.coreplatform.adminservice.model.dto.WorkflowItemDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityWorkflowItem;
import com.mdtlabs.coreplatform.adminservice.model.entity.WorkflowManifest;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityWorkflowItemRepository;
import com.mdtlabs.coreplatform.adminservice.repository.WorkflowManifestRepository;

/**
 * UHIS-3825 (PRD UC-09): the dashboard KPIs and service recipients a facility shows. Which items a workflow has comes
 * from the {@code linkedItems} block of its manifest; only the unchecked ones are stored per facility. Part of the
 * Workflow Builder, so it does nothing while {@code config.version.enabled} is off.
 */
@Service
public class FacilityWorkflowItemService {

    private static final String LINKED_ITEMS = "linkedItems";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> ITEM = new TypeReference<>() {
    };
    /** Codes in error_messages.properties: 1321 "Select at least one clinical workflow.", 1322 "Unknown workflow item: {0}." */
    private static final int NO_WORKFLOW = 1321;
    private static final int UNKNOWN_ITEM = 1322;

    private final WorkflowManifestRepository manifestRepository;
    private final HealthFacilityWorkflowItemRepository itemRepository;
    private final boolean enabled;

    public FacilityWorkflowItemService(WorkflowManifestRepository manifestRepository,
                                       HealthFacilityWorkflowItemRepository itemRepository,
                                       @Value("${config.version.enabled:false}") boolean enabled) {
        this.manifestRepository = manifestRepository;
        this.itemRepository = itemRepository;
        this.enabled = enabled;
    }

    /** Every item with its state at the facility; null while the builder is off, so the page does not show them. */
    public List<WorkflowItemDTO> itemsOf(Long healthFacilityId) {
        if (!enabled) {
            return null;
        }
        Set<String> unselected = unselectedOf(itemRepository.findByHealthFacilityId(healthFacilityId));
        return catalog().stream()
                .map(i -> new WorkflowItemDTO(i.key(), i.clinicalWorkflowId(), i.type(), i.name(), i.dependsOn(),
                        !unselected.contains(i.key())))
                .toList();
    }

    /**
     * Every item, all checked, for a facility that does not exist yet (Create Health Facility, UHIS-4058); null while
     * the builder is off, like {@link #itemsOf(Long)}.
     */
    public List<WorkflowItemDTO> newFacilityItems() {
        return enabled ? catalog() : null;
    }

    /** Refuses a bad request before anything of the facility is saved. */
    public void validate(List<String> unselectedItems, Collection<Long> workflowIds) {
        if (!enabled || Objects.isNull(unselectedItems)) {
            return;
        }
        if (Objects.isNull(workflowIds) || workflowIds.isEmpty()) {
            throw new BadRequestException(NO_WORKFLOW);
        }
        Set<String> known = new HashSet<>(catalog().stream().map(WorkflowItemDTO::key).toList());
        for (String key : unselectedItems) {
            if (!known.contains(key)) {
                throw new BadRequestException(UNKNOWN_ITEM, key);
            }
        }
    }

    /**
     * Saves the unchecked items and says whether anything changed. Only items of a workflow that is on are kept, so a
     * workflow turned off and on again has all its items checked. In the same way an item whose parent ({@code
     * dependsOn}) is unchecked is not kept: it is off while the parent is off (PRD UC-09 rule 1) and checked again when
     * the parent is. Null {@code unselectedItems} keeps the stored choice.
     */
    public boolean save(Long healthFacilityId, List<String> unselectedItems, Set<Long> workflowIds) {
        if (!enabled) {
            return false;
        }
        HealthFacilityWorkflowItem row = itemRepository.findByHealthFacilityId(healthFacilityId);
        Set<String> before = unselectedOf(row);
        Set<String> wanted = Objects.isNull(unselectedItems) ? before : new HashSet<>(unselectedItems);
        List<WorkflowItemDTO> catalog = catalog();
        if (before.isEmpty() && wanted.isEmpty()) {
            return false;
        }
        List<String> next = catalog.stream()
                .filter(i -> wanted.contains(i.key()) && workflowIds.contains(i.clinicalWorkflowId())
                        && (Objects.isNull(i.dependsOn()) || !wanted.contains(i.dependsOn())))
                .map(WorkflowItemDTO::key)
                .toList();
        if (before.equals(new HashSet<>(next))) {
            return false;
        }
        if (Objects.isNull(row)) {
            row = new HealthFacilityWorkflowItem();
            row.setHealthFacilityId(healthFacilityId);
        }
        row.setUnselectedItems(new ArrayList<>(next));
        itemRepository.save(row);
        return true;
    }

    private static Set<String> unselectedOf(HealthFacilityWorkflowItem row) {
        return Objects.isNull(row) || Objects.isNull(row.getUnselectedItems()) ? Set.of() : new HashSet<>(row.getUnselectedItems());
    }

    private List<WorkflowItemDTO> catalog() {
        List<WorkflowItemDTO> items = new ArrayList<>();
        for (WorkflowManifest row : manifestRepository.findByIsDeletedFalseAndIsActiveTrueOrderByClinicalWorkflowId()) {
            for (Map<String, Object> item : linkedItemsOf(row.getManifest())) {
                items.add(new WorkflowItemDTO(String.valueOf(item.get("key")), row.getClinicalWorkflowId(),
                        String.valueOf(item.get("type")), String.valueOf(item.get("name")),
                        item.get("dependsOn") instanceof String d && !d.isBlank() ? d : null, true));
            }
        }
        return items;
    }

    /**
     * The {@code linkedItems} of a manifest's JSON text, each item a JSON object; none when the manifest is empty, not
     * JSON or has no list of items. An entry that is not an object is left out.
     */
    static List<Map<String, Object>> linkedItemsOf(String manifest) {
        if (Objects.isNull(manifest) || manifest.isBlank()) {
            return List.of();
        }
        JsonNode linked;
        try {
            linked = JSON.readTree(manifest).path(LINKED_ITEMS);
        } catch (JacksonException _) {
            return List.of();
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (JsonNode entry : linked) {
            if (entry.isObject()) {
                items.add(JSON.convertValue(entry, ITEM));
            }
        }
        return items;
    }
}

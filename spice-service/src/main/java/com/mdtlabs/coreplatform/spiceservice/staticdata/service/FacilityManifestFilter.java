package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * UHIS-3825 (PRD UC-09): a workflow manifest as one facility's phones get it. The server-only {@code linkedItems} block
 * is taken out, with the dashboard cards and list filters of the items unchecked at the facility. The app already shows
 * only the cards and filters a manifest lists, so it needs no change.
 * <p>
 * A manifest may hold a server-only {@code whenBuilderOn} block: top-level values that replace the manifest's own
 * values only while the Workflow Builder is on (for example a list filter that moves to another workflow). With the
 * builder off the manifest is sent as it was before the builder, so turning it off gives the old behaviour.
 */
public final class FacilityManifestFilter {

    private static final String LINKED_ITEMS = "linkedItems";
    private static final String DASHBOARD = "dashboard";
    private static final String CARD_IDS = "cardIds";
    private static final String LIST_FILTERS = "listFilters";
    private static final String WHEN_BUILDER_ON = "whenBuilderOn";

    private FacilityManifestFilter() {
    }

    /** As {@link #apply(Map, Collection, boolean)} with the Workflow Builder on. */
    public static Map<String, Object> apply(Map<String, Object> manifest, Collection<String> unselectedItems) {
        return apply(manifest, unselectedItems, true);
    }

    /**
     * The stored manifest is not changed; one without {@code linkedItems} or {@code whenBuilderOn} is returned as it
     * is. {@code whenBuilderOn} and the facility's unchecked items are applied only when {@code builderOn}; neither
     * block is ever sent.
     */
    public static Map<String, Object> apply(Map<String, Object> manifest, Collection<String> unselectedItems,
            boolean builderOn) {
        if (Objects.isNull(manifest)
                || !(manifest.containsKey(LINKED_ITEMS) || manifest.containsKey(WHEN_BUILDER_ON))) {
            return manifest;
        }
        Map<String, Object> out = new LinkedHashMap<>(manifest);
        out.remove(WHEN_BUILDER_ON);
        if (builderOn && manifest.get(WHEN_BUILDER_ON) instanceof Map<?, ?> overrides) {
            overrides.forEach((key, value) -> {
                if (!LINKED_ITEMS.equals(key) && !WHEN_BUILDER_ON.equals(key)) {
                    out.put(String.valueOf(key), value);
                }
            });
        }
        out.remove(LINKED_ITEMS);
        if (!builderOn || !(manifest.get(LINKED_ITEMS) instanceof List<?> linked)) {
            return out;
        }
        Set<Object> hiddenCards = hidden(linked, "KPI", unselectedItems);
        if (!hiddenCards.isEmpty() && manifest.get(DASHBOARD) instanceof Map<?, ?> dashboard) {
            Map<Object, Object> copy = new LinkedHashMap<>(dashboard);
            copy.computeIfPresent(CARD_IDS, (k, ids) -> without(ids, hiddenCards));
            out.put(DASHBOARD, copy);
        }
        Set<Object> hiddenFilters = hidden(linked, "SERVICE", unselectedItems);
        if (!hiddenFilters.isEmpty()) {
            out.computeIfPresent(LIST_FILTERS, (k, ids) -> without(ids, hiddenFilters));
        }
        return out;
    }

    /**
     * Ids of the unchecked items, except those a checked item of the workflow lists as well. An item whose
     * {@code dependsOn} item is unchecked counts as unchecked too (for example the tele support KPIs without the NCD
     * service recipient), as on the Health Facility page, where it is greyed out.
     */
    private static Set<Object> hidden(List<?> linked, String type, Collection<String> unselectedItems) {
        Set<Object> hidden = new HashSet<>();
        Set<Object> shown = new HashSet<>();
        for (Object entry : linked) {
            if (entry instanceof Map<?, ?> item && type.equals(item.get("type")) && item.get("ids") instanceof List<?> ids) {
                boolean off = unselectedItems.contains(String.valueOf(item.get("key")))
                        || (item.get("dependsOn") instanceof String parent && unselectedItems.contains(parent));
                (off ? hidden : shown).addAll(ids);
            }
        }
        hidden.removeAll(shown);
        return hidden;
    }

    private static Object without(Object ids, Set<Object> hidden) {
        return ids instanceof List<?> list ? list.stream().filter(id -> !hidden.contains(id)).toList() : ids;
    }
}

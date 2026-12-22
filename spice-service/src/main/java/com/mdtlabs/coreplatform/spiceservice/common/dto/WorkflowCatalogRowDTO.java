package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

/**
 * One row of the admin portal's Workflows screen (WorkflowCatalog): the workflow's key, its name, its clinical forms in
 * the order they are offered, and what health workers see for it in the app (null when it is not a tile).
 * {@code viewOnlyForms} and {@code viewOnlySections} are what the builder keeps out of Step 2 and Translations;
 * {@code visitTabs} are Step 2's visit tabs in order (key = the code a form entry's "visit" mark uses, name = the tab's
 * title), empty for a workflow without visits. {@code appRules} (with {@code {rule}} placeholders for the visit rules'
 * values) and {@code appInputs} are the read-only App rules text.
 */
public record WorkflowCatalogRowDTO(String key, String name, List<String> formTypes, String shownAs,
        List<String> viewOnlyForms, List<String> viewOnlySections, List<VisitTab> visitTabs, List<String> appRules,
        List<String> appInputs) {

    /** One visit tab. */
    public record VisitTab(String key, String name) {
    }

    /** A row with nothing view-only and no visit tabs. */
    public WorkflowCatalogRowDTO(String key, String name, List<String> formTypes, String shownAs) {
        this(key, name, formTypes, shownAs, List.of(), List.of(), List.of(), List.of(), List.of());
    }

    /** The visit tabs of a catalog entry (key to name, in tab order), as a list that keeps the order in JSON. */
    public static List<VisitTab> tabsOf(Map<String, String> visitTabs) {
        return visitTabs.entrySet().stream().map(t -> new VisitTab(t.getKey(), t.getValue())).toList();
    }
}

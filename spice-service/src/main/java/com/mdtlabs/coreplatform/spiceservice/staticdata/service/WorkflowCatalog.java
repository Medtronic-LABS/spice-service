package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowCatalogRow;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowCatalogRepository;

/**
 * The workflows of the admin portal's Workflows screen and the clinical forms each one is made of: one list for the
 * Phase 3 screens (builder off, {@code GET /clinical-forms/workflows}) and the Workflow Builder V1 (builder on).
 * <p>
 * The list is data, not code: the active rows of table {@code workflow_catalog}, one per workflow in
 * {@code display_order}, created and seeded by a migration (user-service V2026_12_16_103 for Bangladesh). Each country
 * has its own server, so its own rows; another country inserts its own. Adding a workflow is one more row. Without rows,
 * or with rows that cannot be used, the list is empty (and the error is logged): nothing about workflows is kept in code.
 * Phones never read it, so running workflows are not affected. Columns (camelCase below = the column in snake_case):
 * {@code workflowKey} (below {@code key}), {@code name}, {@code formTypes}, {@code viewOnlyForms},
 * {@code viewOnlySections}, {@code shownAs}, {@code tileManifest} / {@code tileLabel}, {@code visitTabs}
 * ({@code [{"key": "FIRST", "name": "ANC 1st visit"}, ...]}), {@code ageClinicalWorkflow} / {@code ageSubModule}
 * (below {@code eligibility}), {@code appRules}, {@code appInputs}.
 * <p>
 * {@code viewOnlyForms} and {@code viewOnlySections} (section ids) are what the builder keeps out of Step 2 and
 * Translations and refuses to change (PRD V1: recommendations and referrals stay as they are). They stay in the forms,
 * so phones keep showing them.
 * {@code visitTabs} are the visit tabs of Step 2 (PRD UC-04), as many as the workflow needs, in the order shown; a tab's
 * {@code key} is any code the forms use. A question whose form entry has {@code "visit": "<key>"} (or a list of keys,
 * {@code "visit": ["V2", "V3"]}) is in those tabs only, every other question in all of them. The marks copy the app's
 * own rules (PRD 4.2: rules of existing questions stay in the app in V1); the app does not read them.
 * {@code eligibility} names the stored age rows the workflow edits (PRD 4.4, UHIS-3822): the assessment rows of
 * {@code clinical_workflow.name = clinicalWorkflow} with that {@code subModule} (null = none). Leave it out when the
 * workflow has no editable ages. Workflows naming the same rows share one age rule on the phone (ANC and PNC), so a
 * change of one changes the others; the builder says so.
 * {@code appRules} and {@code appInputs} are the read-only "App rules" text (PRD UC-02 step 5, 4.4): rules that stay in
 * the app's code, in words. {@code {key}} in a rule is the value in force of that visit rule (GET /workflow-rules),
 * e.g. {@code {postnatalWindowDays}} or {@code {ancRevisitDays.highRisk}}; a rule that is only {@code {childVisitSchedule}}
 * lists the schedule's bands. Write them from the app code of the country's app.
 * A workflow's {@code key} links it to its versions: keep it. Its forms must stay those of its live version (the
 * builder refuses to load a workflow whose forms changed, so its history stays true).
 */
@Component
public class WorkflowCatalog {

    /** A form entry's visit mark: one visit tab key, or a list of them. */
    public static final String VISIT = "visit";
    private static final String APP_RULES = "appRules";
    private static final String APP_INPUTS = "appInputs";

    /**
     * One workflow. {@code shownAs} is what health workers see for it in the app (its tile), null for the
     * registrations, which are not a tile. {@code manifestSlug} is the slug of the workflow manifest phones read, where the published display
     * name goes (UHIS-3821); null for a workflow that is not a tile (the registrations). {@code labelKey} names the
     * label inside a manifest shared by several tiles (RMNCH: the app's sub-module ids anc, pncMother, pncChild); null
     * when the manifest is the workflow's own. {@code visitTabs} maps each visit tab's key to its name, in tab order.
     * {@code ages} is the stored age rule it edits, null when none; {@code appRules} and {@code appInputs} the App rules text.
     */
    public record Entry(String key, String name, List<String> formTypes, String shownAs, String manifestSlug,
            String labelKey, List<String> viewOnlyForms, List<String> viewOnlySections, Map<String, String> visitTabs,
            AgeRule ages, List<String> appRules, List<String> appInputs) {

        public Entry {
            viewOnlyForms = Objects.isNull(viewOnlyForms) ? List.of() : List.copyOf(viewOnlyForms);
            viewOnlySections = Objects.isNull(viewOnlySections) ? List.of() : List.copyOf(viewOnlySections);
            visitTabs = Objects.isNull(visitTabs) ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(visitTabs));
            appRules = Objects.isNull(appRules) ? List.of() : List.copyOf(appRules);
            appInputs = Objects.isNull(appInputs) ? List.of() : List.copyOf(appInputs);
        }

        /** An entry with no age rule and no App rules text. */
        public Entry(String key, String name, List<String> formTypes, String shownAs, String manifestSlug, String labelKey,
                List<String> viewOnlyForms, List<String> viewOnlySections, Map<String, String> visitTabs) {
            this(key, name, formTypes, shownAs, manifestSlug, labelKey, viewOnlyForms, viewOnlySections, visitTabs, null,
                    List.of(), List.of());
        }

        /** The same entry with its age rule (and the workflows sharing it) filled in. */
        Entry withAges(AgeRule rule) {
            return new Entry(key, name, formTypes, shownAs, manifestSlug, labelKey, viewOnlyForms, viewOnlySections,
                    visitTabs, rule, appRules, appInputs);
        }

        /** An entry with no visit tabs. */
        public Entry(String key, String name, List<String> formTypes, String shownAs, String manifestSlug, String labelKey,
                List<String> viewOnlyForms, List<String> viewOnlySections) {
            this(key, name, formTypes, shownAs, manifestSlug, labelKey, viewOnlyForms, viewOnlySections, Map.of());
        }

        /** An entry with nothing view-only and no visit tabs. */
        public Entry(String key, String name, List<String> formTypes, String shownAs, String manifestSlug, String labelKey) {
            this(key, name, formTypes, shownAs, manifestSlug, labelKey, List.of(), List.of(), Map.of());
        }

        /** True when the workflow is a tile in the app, so it has a display name. */
        public boolean hasTile() {
            return manifestSlug != null;
        }

        /** True when the builder shows and changes this form of the workflow (not a view-only one). */
        public boolean isEditable(String formType) {
            return !viewOnlyForms.contains(formType);
        }
    }

    /**
     * The stored age rows a workflow edits: the assessment rows of clinical workflow {@code clinicalWorkflow} with this
     * {@code subModule} (null = none). {@code sharedKeys} / {@code sharedNames} are the other workflows of the catalog
     * that name the same rows (one age rule on the phone), empty when none.
     */
    public record AgeRule(String clinicalWorkflow, String subModule, List<String> sharedKeys, List<String> sharedNames) {

        public AgeRule {
            sharedKeys = Objects.isNull(sharedKeys) ? List.of() : List.copyOf(sharedKeys);
            sharedNames = Objects.isNull(sharedNames) ? List.of() : List.copyOf(sharedNames);
        }

        boolean sameRows(AgeRule other) {
            return Objects.nonNull(other) && clinicalWorkflow.equals(other.clinicalWorkflow())
                    && Objects.equals(subModule, other.subModule());
        }
    }

    private final WorkflowCatalogRepository repository;

    public WorkflowCatalog(WorkflowCatalogRepository repository) {
        this.repository = repository;
    }

    /** The builder's workflows, in order, from table workflow_catalog; empty without usable rows. */
    public List<Entry> entries() {
        List<WorkflowCatalogRow> rows;
        try {
            rows = Objects.isNull(repository) ? List.of()
                    : repository.findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrderAscIdAsc();
        } catch (RuntimeException e) {
            Logger.logError("The workflow_catalog table cannot be read; the Workflows list is empty", e);
            return List.of();
        }
        if (rows.isEmpty()) {
            Logger.logError("No active workflow_catalog rows: the Workflows list is empty");
            return List.of();
        }
        try {
            return fromRows(rows);
        } catch (IllegalArgumentException e) {
            Logger.logError("The workflow_catalog rows cannot be used (" + e.getMessage() + "); the Workflows list is empty", e);
            return List.of();
        }
    }

    /** The entry with this key, or null. */
    public Entry byKey(String key) {
        return entries().stream().filter(e -> e.key().equals(key)).findFirst().orElse(null);
    }

    /** The entry whose forms include this form type, or null. */
    public Entry byFormType(String formType) {
        return entries().stream().filter(e -> e.formTypes().contains(formType)).findFirst().orElse(null);
    }

    /** The table's rows as entries; refuses (IllegalArgumentException) a list a workflow could be lost or mixed up in. */
    static List<Entry> fromRows(List<WorkflowCatalogRow> rows) {
        return fromItems(rows.stream().map(WorkflowCatalog::itemOf).toList());
    }

    /** One row as the fields {@link #fromItems} checks. */
    static Map<String, Object> itemOf(WorkflowCatalogRow row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("key", row.getWorkflowKey());
        item.put("name", row.getName());
        item.put("formTypes", row.getFormTypes());
        item.put("viewOnlyForms", row.getViewOnlyForms());
        item.put("viewOnlySections", row.getViewOnlySections());
        item.put("shownAs", row.getShownAs());
        Map<String, Object> tile = new LinkedHashMap<>();
        tile.put("manifest", row.getTileManifest());
        tile.put("label", row.getTileLabel());
        item.put("tile", tile);
        item.put("visitTabs", row.getVisitTabs());
        if (Objects.nonNull(row.getAgeClinicalWorkflow()) || Objects.nonNull(row.getAgeSubModule())) {
            Map<String, Object> ages = new LinkedHashMap<>();
            ages.put("clinicalWorkflow", row.getAgeClinicalWorkflow());
            ages.put("subModule", row.getAgeSubModule());
            item.put("eligibility", ages);
        }
        item.put(APP_RULES, row.getAppRules());
        item.put(APP_INPUTS, row.getAppInputs());
        return item;
    }

    /** Checks the workflows (key, forms, view-only parts, visit tabs, ages, App rules) and makes the entries. */
    static List<Entry> fromItems(List<?> list) {
        if (Objects.isNull(list) || list.isEmpty()) {
            throw new IllegalArgumentException("it has no workflows");
        }
        List<Entry> out = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        Set<String> forms = new HashSet<>();
        for (Object item : list) {
            out.add(entryOf(item, keys, forms));
        }
        return withSharing(out);
    }

    /** One workflow of the catalog; {@code keys} and {@code forms} collect what earlier ones used, to refuse repeats. */
    private static Entry entryOf(Object item, Set<String> keys, Set<String> forms) {
        if (!(item instanceof Map<?, ?> w) || !(w.get("key") instanceof String key) || key.isBlank()) {
            throw new IllegalArgumentException("a workflow has no key");
        }
        List<String> formTypes = strings(w.get("formTypes"));
        if (formTypes.isEmpty()) {
            throw new IllegalArgumentException("workflow " + key + " has no forms");
        }
        if (!keys.add(key)) {
            throw new IllegalArgumentException("workflow " + key + " is listed twice");
        }
        for (String formType : formTypes) {
            if (!forms.add(formType)) {
                throw new IllegalArgumentException("form " + formType + " is in two workflows");
            }
        }
        Map<?, ?> tile = w.get("tile") instanceof Map<?, ?> t ? t : Map.of();
        List<String> viewOnlyForms = strings(w.get("viewOnlyForms"));
        if (!formTypes.containsAll(viewOnlyForms)) {
            throw new IllegalArgumentException("workflow " + key + " has a view-only form that is not one of its forms");
        }
        Map<String, String> visitTabs = visitTabs(key, w.get("visitTabs"));
        return new Entry(key, textOr(w.get("name"), key), formTypes, textOr(w.get("shownAs"), null),
                tile.get("manifest") instanceof String m ? m : null,
                tile.get("label") instanceof String l ? l : null, viewOnlyForms, strings(w.get("viewOnlySections")),
                visitTabs, ageRule(key, w.get("eligibility")), texts(key, APP_RULES, w.get(APP_RULES)),
                texts(key, APP_INPUTS, w.get(APP_INPUTS)));
    }

    /** The value when it is a text that is not blank, otherwise {@code fallback}. */
    private static String textOr(Object value, String fallback) {
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }

    /** A workflow's {@code eligibility}: null when left out; it needs a clinical workflow name. */
    private static AgeRule ageRule(String workflow, Object value) {
        if (Objects.isNull(value)) {
            return null;
        }
        if (!(value instanceof Map<?, ?> rule) || !(rule.get("clinicalWorkflow") instanceof String name) || name.isBlank()) {
            throw new IllegalArgumentException("workflow " + workflow + ": eligibility needs a clinicalWorkflow");
        }
        Object sub = rule.get("subModule");
        if (Objects.nonNull(sub) && !(sub instanceof String)) {
            throw new IllegalArgumentException("workflow " + workflow + ": eligibility subModule must be text");
        }
        String subModule = sub instanceof String t && !t.isBlank() ? t : null;
        return new AgeRule(name, subModule, List.of(), List.of());
    }

    /** Fills in, for each age rule, the other workflows naming the same rows (in catalog order). */
    private static List<Entry> withSharing(List<Entry> entries) {
        List<Entry> out = new ArrayList<>();
        for (Entry entry : entries) {
            AgeRule rule = entry.ages();
            if (Objects.isNull(rule)) {
                out.add(entry);
                continue;
            }
            List<Entry> others = entries.stream()
                    .filter(e -> e != entry && rule.sameRows(e.ages())).toList();
            out.add(entry.withAges(new AgeRule(rule.clinicalWorkflow(), rule.subModule(),
                    others.stream().map(Entry::key).toList(),
                    others.stream().map(e -> Objects.nonNull(e.shownAs()) ? e.shownAs() : e.name()).toList())));
        }
        return out;
    }

    /** A list of texts ({@code appRules}, {@code appInputs}); blank ones are refused, left out = none. */
    private static List<String> texts(String workflow, String field, Object value) {
        if (Objects.isNull(value)) {
            return List.of();
        }
        if (!(value instanceof List<?> list) || list.stream().anyMatch(t -> !(t instanceof String text) || text.isBlank())) {
            throw new IllegalArgumentException("workflow " + workflow + ": " + field + " must be a list of texts");
        }
        return list.stream().map(String.class::cast).toList();
    }

    /** A workflow's visit tabs, key to name in tab order; each needs a key, a name, and a key of its own. */
    private static Map<String, String> visitTabs(String workflow, Object value) {
        Map<String, String> tabs = new LinkedHashMap<>();
        if (Objects.isNull(value)) {
            return tabs;
        }
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException("workflow " + workflow + ": visitTabs must be a list");
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> tab) || !(tab.get("key") instanceof String key) || key.isBlank()
                    || !(tab.get("name") instanceof String name) || name.isBlank()) {
                throw new IllegalArgumentException("workflow " + workflow + " has a visit tab without a key or a name");
            }
            if (Objects.nonNull(tabs.put(key, name))) {
                throw new IllegalArgumentException("workflow " + workflow + " has visit tab " + key + " twice");
            }
        }
        return tabs;
    }

    /** The visit tab keys of a form entry's {@code visit} mark: one key or a list of keys; empty when unmarked. */
    public static List<String> visitsOf(JsonNode mark) {
        if (Objects.isNull(mark) || mark.isNull() || mark.isMissingNode()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        if (mark.isArray()) {
            mark.forEach(v -> {
                if (v.isString() && !v.asString().isBlank()) {
                    out.add(v.asString());
                }
            });
        } else if (mark.isString() && !mark.asString().isBlank()) {
            out.add(mark.asString());
        }
        return out;
    }

    private static List<String> strings(Object value) {
        return value instanceof List<?> list
                ? list.stream().filter(String.class::isInstance).map(String.class::cast).toList() : List.of();
    }
}

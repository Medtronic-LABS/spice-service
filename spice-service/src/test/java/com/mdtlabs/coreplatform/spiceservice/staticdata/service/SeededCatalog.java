package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;

import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowCatalogRow;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowCatalogRepository;

/**
 * Bangladesh's workflow list for tests: the same workflows as the rows user-service inserts into table workflow_catalog
 * (V2026_12_16_103__CREATE_WORKFLOW_CATALOG.sql), written as JSON for reading. The list lives in that table, not in code.
 */
final class SeededCatalog {

    static final String JSON = """
            {"workflows": [
              {"key": "member-registration",
               "name": "Member registration",
               "formTypes": ["household_member_registration", "external_member_registration", "registration"]},
              {"key": "household-registration",
               "name": "Household registration",
               "formTypes": ["household_registration"]},
              {"key": "pw-registration",
               "name": "Pregnant woman registration",
               "formTypes": ["pwProfile"],
               "shownAs": "Pregnant Women Registration",
               "tile": {"manifest": "pwProfile"},
               "eligibility": {"clinicalWorkflow": "pwProfile"},
               "appRules": ["Hidden if already done today.", "Hidden once {postnatalWindowDays} have passed since the last period of an active pregnancy.", "Hidden within {postnatalWindowDays} after delivery."],
               "appInputs": ["Days since last period", "Delivery recorded; days since delivery", "Done today; days since the last visit of this workflow; last visit high-risk"]},
              {"key": "anc",
               "name": "Antenatal care",
               "formTypes": ["anc", "rmnch_anc_summary"],
               "shownAs": "ANC",
               "tile": {"manifest": "rmnch", "label": "anc"},
               "viewOnlyForms": ["rmnch_anc_summary"],
               "visitTabs": [{"key": "FIRST", "name": "ANC 1st visit"}, {"key": "FOLLOW_UP", "name": "ANC follow-up"}],
               "eligibility": {"clinicalWorkflow": "rmnch"},
               "appRules": ["Shown only during an active pregnancy: a last period date is recorded, no delivery or abortion is recorded, and the due date is not more than {overdueGraceDays} ago.", "Shown only once at least {lmpThresholdDays} have passed since the last period.", "Hidden for {ancRevisitDays.normal} after an ANC visit, or {ancRevisitDays.highRisk} if that visit was high-risk."],
               "appInputs": ["Days since last period", "Days since due date (EDD)", "Abortion recorded", "Done today; days since the last visit of this workflow; last visit high-risk"]},
              {"key": "pnc",
               "name": "Postnatal care",
               "formTypes": ["pncMother", "rmnch_pnc_summary"],
               "shownAs": "PNC",
               "tile": {"manifest": "rmnch", "label": "pncMother"},
               "viewOnlyForms": ["rmnch_pnc_summary"],
               "visitTabs": [{"key": "FIRST", "name": "PNC 1st visit"}, {"key": "FOLLOW_UP", "name": "PNC follow-up"}],
               "eligibility": {"clinicalWorkflow": "rmnch"},
               "appRules": ["Shown only within {postnatalWindowDays} after delivery.", "Hidden for the rest of the day after a PNC visit."],
               "appInputs": ["Delivery recorded; days since delivery", "Done today; days since the last visit of this workflow; last visit high-risk"]},
              {"key": "child",
               "name": "Child health visit",
               "formTypes": ["pncChild"],
               "shownAs": "Child Health",
               "tile": {"manifest": "rmnch", "label": "pncChild"},
               "appRules": ["Under 42 days old: hidden for the rest of the day after a visit.", "From 42 days old: after a visit, the next one cannot be opened for 15 days.", "{childVisitSchedule}"]},
              {"key": "pregnancy-outcome",
               "name": "Pregnancy outcome",
               "formTypes": ["pregnancyOutcome"],
               "shownAs": "Pregnancy Outcome",
               "tile": {"manifest": "pregnancyOutcome"},
               "eligibility": {"clinicalWorkflow": "pregnancyOutcome"},
               "appRules": ["Hidden if already done today.", "Hidden within {postnatalWindowDays} after delivery."],
               "appInputs": ["Delivery recorded; days since delivery", "Done today; days since the last visit of this workflow; last visit high-risk"]},
              {"key": "family-planning",
               "name": "Family planning",
               "formTypes": ["family_planning"],
               "shownAs": "Family Planning",
               "tile": {"manifest": "family_planning"},
               "eligibility": {"clinicalWorkflow": "family_planning"},
               "appRules": ["Shown only for married members.", "Hidden for 15 days after a family planning service.", "Hidden while pregnant: {postnatalWindowDays} or more since the last period, with no delivery recorded."],
               "appInputs": ["Days since last period", "Delivery recorded; days since delivery", "Done today; days since the last visit of this workflow; last visit high-risk", "Marital status"]},
              {"key": "ncd",
               "name": "NCD",
               "formTypes": ["ncd", "ncd_summary", "enrollment"],
               "shownAs": "NCD",
               "tile": {"manifest": "ncd"},
               "viewOnlyForms": ["ncd_summary"],
               "visitTabs": [{"key": "FIRST", "name": "NCD screening"}, {"key": "FOLLOW_UP", "name": "NCD follow-up assessment"}],
               "eligibility": {"clinicalWorkflow": "ncd"},
               "appRules": ["At most 2 a day, at least 2 hours apart."],
               "appInputs": ["Visits today; hours since the last visit"]},
              {"key": "eye-care",
               "name": "Eye Care",
               "formTypes": ["eye_care"],
               "shownAs": "Eye Care",
               "tile": {"manifest": "eye_care"},
               "eligibility": {"clinicalWorkflow": "eye_care"},
               "appRules": ["At most 2 a day."],
               "appInputs": ["Visits today; hours since the last visit"]},
              {"key": "cataract",
               "name": "Cataract",
               "formTypes": ["cataract"],
               "shownAs": "Cataract",
               "tile": {"manifest": "cataract"},
               "viewOnlySections": ["referralInformation"],
               "eligibility": {"clinicalWorkflow": "cataract"},
               "appRules": ["At most 2 a day."],
               "appInputs": ["Visits today; hours since the last visit"]},
              {"key": "communicable",
               "name": "Communicable diseases",
               "formTypes": ["other_services"],
               "shownAs": "Communicable Diseases",
               "tile": {"manifest": "other_services"},
               "eligibility": {"clinicalWorkflow": "other_services"},
               "appRules": ["Hidden for the rest of the day after a visit."]}
            ]}
            """;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    static final List<WorkflowCatalogRow> ROWS = rowsOf(JSON);

    /** The rows the repository returns: switched-off rows (is_active = false) are left out. */
    static final List<WorkflowCatalog.Entry> ENTRIES = WorkflowCatalog.fromRows(activeOf(ROWS));

    private SeededCatalog() {
    }

    /** A catalog that reads the seeded rows (all 12 switched on). */
    static WorkflowCatalog catalog() {
        return catalogOf(ROWS);
    }

    /** A catalog that reads these table rows. */
    static WorkflowCatalog catalogOf(List<WorkflowCatalogRow> rows) {
        WorkflowCatalogRepository repository = mock(WorkflowCatalogRepository.class);
        when(repository.findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrderAscIdAsc()).thenReturn(activeOf(rows));
        return new WorkflowCatalog(repository);
    }

    /** A catalog of the seeded rows with these workflows switched off (is_active = false). */
    static WorkflowCatalog switchedOff(String... keys) {
        List<String> off = List.of(keys);
        List<WorkflowCatalogRow> rows = rowsOf(JSON);
        rows.forEach(row -> row.setActive(!off.contains(row.getWorkflowKey())));
        return catalogOf(rows);
    }

    /** Only the switched-on rows, as the repository query returns them. */
    static List<WorkflowCatalogRow> activeOf(List<WorkflowCatalogRow> rows) {
        return rows.stream().filter(WorkflowCatalogRow::isActive).toList();
    }

    /** The workflows of a {"workflows": [...]} JSON, checked as the table's rows are (any shape, for refusal tests). */
    @SuppressWarnings("unchecked")
    static List<WorkflowCatalog.Entry> parse(String json) {
        try {
            Map<String, Object> body = MAPPER.readValue(json, Map.class);
            return WorkflowCatalog.fromItems((List<?>) body.get("workflows"));
        } catch (tools.jackson.core.JacksonException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Table rows (as the migration inserts them) from a {"workflows": [...]} JSON. */
    @SuppressWarnings("unchecked")
    static List<WorkflowCatalogRow> rowsOf(String json) {
        try {
            List<Map<String, Object>> items = (List<Map<String, Object>>) MAPPER.readValue(json, Map.class).get("workflows");
            List<WorkflowCatalogRow> rows = new ArrayList<>();
            for (Map<String, Object> w : items) {
                WorkflowCatalogRow row = new WorkflowCatalogRow();
                row.setId((long) rows.size() + 1);
                row.setDisplayOrder(rows.size() + 1);
                row.setWorkflowKey((String) w.get("key"));
                row.setName((String) w.get("name"));
                row.setFormTypes((List<String>) w.get("formTypes"));
                row.setViewOnlyForms((List<String>) w.getOrDefault("viewOnlyForms", List.of()));
                row.setViewOnlySections((List<String>) w.getOrDefault("viewOnlySections", List.of()));
                row.setShownAs((String) w.get("shownAs"));
                Map<String, Object> tile = (Map<String, Object>) w.getOrDefault("tile", Map.of());
                row.setTileManifest((String) tile.get("manifest"));
                row.setTileLabel((String) tile.get("label"));
                row.setVisitTabs((List<Map<String, String>>) w.get("visitTabs"));
                Map<String, Object> ages = (Map<String, Object>) w.getOrDefault("eligibility", Map.of());
                row.setAgeClinicalWorkflow((String) ages.get("clinicalWorkflow"));
                row.setAgeSubModule((String) ages.get("subModule"));
                row.setAppRules((List<String>) w.getOrDefault("appRules", List.of()));
                row.setAppInputs((List<String>) w.getOrDefault("appInputs", List.of()));
                row.setActive(!Boolean.FALSE.equals(w.get("active")));
                rows.add(row);
            }
            return rows;
        } catch (tools.jackson.core.JacksonException e) {
            throw new IllegalStateException(e);
        }
    }
}

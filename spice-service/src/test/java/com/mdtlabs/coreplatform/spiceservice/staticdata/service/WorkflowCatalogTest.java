package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowCatalogRow;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowCatalogRepository;

class WorkflowCatalogTest {

    private static final String TWO = """
            {"workflows":[
              {"key":"anc","name":"Antenatal care","formTypes":["anc","rmnch_anc_summary"],"shownAs":"ANC",
               "tile":{"manifest":"rmnch","label":"anc"}},
              {"key":"ncd","name":"NCD","formTypes":["ncd"]}
            ]}""";

    private static WorkflowCatalog catalogWith(String json) {
        return SeededCatalog.catalogOf(SeededCatalog.rowsOf(json));
    }

    @Test
    void withoutRowsTheListIsEmptyNothingIsKeptInCode() {
        assertTrue(new WorkflowCatalog(null).entries().isEmpty());
        assertTrue(SeededCatalog.catalogOf(List.of()).entries().isEmpty());
        WorkflowCatalogRepository broken = mock(WorkflowCatalogRepository.class);
        when(broken.findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrderAscIdAsc()).thenThrow(new IllegalStateException("db"));
        assertTrue(new WorkflowCatalog(broken).entries().isEmpty(), "a table that cannot be read gives no list");
    }

    @Test
    void theSeededRowsShowAllTwelveWorkflows() {
        assertEquals(List.of("member-registration", "household-registration", "pw-registration", "anc", "pnc", "child",
                "pregnancy-outcome", "family-planning", "ncd", "eye-care", "cataract", "communicable"),
                SeededCatalog.catalog().entries().stream().map(WorkflowCatalog.Entry::key).toList());
        assertTrue(!SeededCatalog.catalog().byKey("member-registration").hasTile());
        assertNull(SeededCatalog.catalog().byKey("member-registration").ages());
        assertEquals("rmnch", byKey("pnc").manifestSlug());
        assertEquals("pncMother", byKey("pnc").labelKey());
        assertTrue(!catalogWith(TWO).byKey("ncd").hasTile());
    }

    @Test
    void aSwitchedOffRowIsNotShown() {
        WorkflowCatalog some = SeededCatalog.switchedOff("member-registration", "household-registration");
        assertEquals(List.of("pw-registration", "anc", "pnc", "child",
                "pregnancy-outcome", "family-planning", "ncd", "eye-care", "cataract", "communicable"),
                some.entries().stream().map(WorkflowCatalog.Entry::key).toList());
        assertNull(some.byKey("member-registration"));
        assertNull(some.byFormType("household_registration"));
    }

    @Test
    void theTableRowsDecideTheList() {
        WorkflowCatalog catalog = catalogWith(TWO);

        assertEquals(List.of("anc", "ncd"), catalog.entries().stream().map(WorkflowCatalog.Entry::key).toList());
        assertEquals("Antenatal care", catalog.byKey("anc").name());
        assertTrue(catalog.byKey("anc").hasTile());
        assertEquals("ncd", catalog.byFormType("ncd").key());
        assertEquals("NCD", catalog.byKey("ncd").name());
        assertEquals("ANC", catalog.byKey("anc").shownAs());
        assertNull(catalog.byKey("ncd").shownAs(), "not a tile: nothing shown to health workers");
        assertNull(catalog.byKey("pnc"));
        assertNull(catalog.byFormType("pncMother"));
    }

    @Test
    void rowsThatCouldMixUpAWorkflowGiveAnEmptyList() {
        assertTrue(catalogWith("{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"]},"
                + "{\"key\":\"a\",\"formTypes\":[\"y\"]}]}").entries().isEmpty(), "the same key twice");
    }

    @Test
    void aTableRowBecomesItsEntry() {
        WorkflowCatalogRow row = new WorkflowCatalogRow();
        row.setWorkflowKey("mch");
        row.setName("Mother care");
        row.setFormTypes(List.of("mch", "mch_summary"));
        row.setViewOnlyForms(List.of("mch_summary"));
        row.setShownAs("MCH");
        row.setTileManifest("maternal");
        row.setTileLabel("mother");
        row.setVisitTabs(List.of(Map.of("key", "V1", "name", "Visit 1"), Map.of("key", "V2", "name", "Visit 2")));
        row.setAgeClinicalWorkflow("maternal");
        row.setAppRules(List.of("At most 1 a day."));
        row.setAppInputs(List.of("Days since delivery"));
        WorkflowCatalog.Entry e = SeededCatalog.catalogOf(List.of(row)).byKey("mch");
        assertEquals("Mother care", e.name());
        assertEquals(List.of("mch", "mch_summary"), e.formTypes());
        assertTrue(!e.isEditable("mch_summary"));
        assertTrue(e.viewOnlySections().isEmpty(), "a NULL list is empty");
        assertEquals("maternal", e.manifestSlug());
        assertEquals("mother", e.labelKey());
        assertEquals(List.of("V1", "V2"), List.copyOf(e.visitTabs().keySet()));
        assertEquals("maternal", e.ages().clinicalWorkflow());
        assertNull(e.ages().subModule());
        assertEquals(List.of("At most 1 a day."), e.appRules());
        assertEquals(List.of("Days since delivery"), e.appInputs());

        row.setAgeClinicalWorkflow(null);
        row.setAgeSubModule("mother");
        assertTrue(SeededCatalog.catalogOf(List.of(row)).entries().isEmpty(), "a sub-module needs its clinical workflow");
    }

    @Test
    void theSummaryFormsAndTheReferralSectionAreViewOnlyInTheSeededRows() {
        assertEquals(List.of("rmnch_anc_summary"), byKey("anc").viewOnlyForms());
        assertEquals(List.of("rmnch_pnc_summary"), byKey("pnc").viewOnlyForms());
        assertEquals(List.of("ncd_summary"), byKey("ncd").viewOnlyForms());
        assertEquals(List.of("referralInformation"), byKey("cataract").viewOnlySections());
        assertTrue(byKey("anc").isEditable("anc"));
        assertTrue(!byKey("anc").isEditable("rmnch_anc_summary"));
        assertTrue(byKey("family-planning").viewOnlyForms().isEmpty());
    }

    @Test
    void theRowSetsWhatIsViewOnly() {
        List<WorkflowCatalog.Entry> entries = SeededCatalog.parse("{\"workflows\":[{\"key\":\"anc\",\"formTypes\":[\"anc\",\"s\"],"
                + "\"viewOnlyForms\":[\"s\"],\"viewOnlySections\":[\"ref\"]},{\"key\":\"fp\",\"formTypes\":[\"fp\"]}]}");
        assertEquals(List.of("s"), entries.get(0).viewOnlyForms());
        assertEquals(List.of("ref"), entries.get(0).viewOnlySections());
        assertTrue(entries.get(1).viewOnlyForms().isEmpty());
        assertTrue(entries.get(1).viewOnlySections().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"],\"viewOnlyForms\":[\"y\"]}]}"));
    }

    private static WorkflowCatalog.Entry byKey(String key) {
        return SeededCatalog.ENTRIES.stream().filter(e -> e.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    void aListThatCouldLoseOrMixUpAWorkflowIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse("{\"workflows\":[]}"));
        List<WorkflowCatalogRow> listInput = List.of();
        assertThrows(IllegalArgumentException.class, () -> WorkflowCatalog.fromRows(listInput));
        assertThrows(IllegalArgumentException.class,
                () -> SeededCatalog.parse("{\"workflows\":[{\"formTypes\":[\"anc\"]}]}"));
        assertThrows(IllegalArgumentException.class,
                () -> SeededCatalog.parse("{\"workflows\":[{\"key\":\"anc\",\"formTypes\":[]}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"]},{\"key\":\"a\",\"formTypes\":[\"y\"]}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"]},{\"key\":\"b\",\"formTypes\":[\"x\"]}]}"));
    }

    /** UHIS-3832: in Bangladesh ANC, PNC and NCD have two visit tabs in Step 2; their names are data, not code. */
    @Test
    void ancPncAndNcdHaveVisitTabsInTheSeededRows() {
        assertEquals(Map.of("FIRST", "ANC 1st visit", "FOLLOW_UP", "ANC follow-up"), byKey("anc").visitTabs());
        assertEquals(Map.of("FIRST", "PNC 1st visit", "FOLLOW_UP", "PNC follow-up"), byKey("pnc").visitTabs());
        assertEquals(Map.of("FIRST", "NCD screening", "FOLLOW_UP", "NCD follow-up assessment"), byKey("ncd").visitTabs());
        assertEquals(List.of("FIRST", "FOLLOW_UP"), List.copyOf(byKey("anc").visitTabs().keySet()));
        assertEquals(3, SeededCatalog.ENTRIES.stream().filter(e -> !e.visitTabs().isEmpty()).count());
    }

    /** Any number of visit tabs with any keys, in the row's order (e.g. four ANC contacts in another country). */
    @Test
    void aWorkflowCanHaveAnyNumberOfVisitTabsInTheRowsOrder() {
        List<WorkflowCatalog.Entry> entries = SeededCatalog.parse("{\"workflows\":[{\"key\":\"anc\",\"formTypes\":[\"anc\"],"
                + "\"visitTabs\":[{\"key\":\"V4\",\"name\":\"Visit 4\"},{\"key\":\"V1\",\"name\":\"Visit 1\"},"
                + "{\"key\":\"V2\",\"name\":\"Visit 2\"},{\"key\":\"V3\",\"name\":\"Visit 3\"}]},"
                + "{\"key\":\"fp\",\"formTypes\":[\"fp\"]}]}");
        assertEquals(List.of("V4", "V1", "V2", "V3"), List.copyOf(entries.get(0).visitTabs().keySet()));
        assertEquals("Visit 2", entries.get(0).visitTabs().get("V2"));
        assertTrue(entries.get(1).visitTabs().isEmpty());
    }

    @Test
    void aVisitTabNeedsAKeyANameAndAKeyOfItsOwn() {
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"],\"visitTabs\":[{\"key\":\"V1\",\"name\":\" \"}]}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"],\"visitTabs\":[{\"name\":\"Visit 1\"}]}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"],\"visitTabs\":[{\"key\":\"V1\",\"name\":\"A\"},"
                        + "{\"key\":\"V1\",\"name\":\"B\"}]}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"x\"],\"visitTabs\":{\"FIRST\":\"First\"}}]}"));
    }

    @Test
    void aMarkIsOneVisitOrAListOfVisits() throws Exception {
        tools.jackson.databind.ObjectMapper mapper = new tools.jackson.databind.ObjectMapper();
        assertEquals(List.of("FIRST"), WorkflowCatalog.visitsOf(mapper.readTree("\"FIRST\"")));
        assertEquals(List.of("V2", "V3"), WorkflowCatalog.visitsOf(mapper.readTree("[\"V2\",\"V3\"]")));
        assertTrue(WorkflowCatalog.visitsOf(null).isEmpty());
        assertTrue(WorkflowCatalog.visitsOf(mapper.readTree("\"\"")).isEmpty());
    }

    @Test
    void theAgeRuleOfAWorkflowComesFromTheRowAndSharingIsWorkedOut() {
        WorkflowCatalog bd = SeededCatalog.catalog();
        WorkflowCatalog.AgeRule anc = bd.byKey("anc").ages();
        assertEquals("rmnch", anc.clinicalWorkflow());
        assertNull(anc.subModule());
        assertEquals(List.of("pnc"), anc.sharedKeys());
        assertEquals(List.of("PNC"), anc.sharedNames());
        assertEquals(List.of("anc"), bd.byKey("pnc").ages().sharedKeys());
        assertTrue(bd.byKey("ncd").ages().sharedKeys().isEmpty());
        assertNull(bd.byKey("child").ages(), "child health has no editable ages");

        WorkflowEligibility.Scope scope = WorkflowEligibility.scopeOf(bd.byKey("anc"));
        assertEquals("rmnch", scope.workflowName());
        assertEquals("PNC", scope.sharedWith());
        assertNull(WorkflowEligibility.scopeOf(bd.byKey("ncd")).sharedWith());
        assertNull(WorkflowEligibility.scopeOf(bd.byKey("child")));
        assertEquals(List.of("pnc"), WorkflowEligibility.sharing(bd.byKey("anc")));
        assertTrue(WorkflowEligibility.sharing(bd.byKey("child")).isEmpty());
    }

    @Test
    void anotherCountryNamesItsOwnRowsAndAppRules() {
        List<WorkflowCatalog.Entry> list = SeededCatalog.parse("""
                {"workflows":[
                  {"key":"mch","name":"Mother care","formTypes":["mch"],"shownAs":"MCH",
                   "eligibility":{"clinicalWorkflow":"maternal","subModule":"mother"},
                   "appRules":["Hidden for {revisitDays} after a visit."],"appInputs":["Days since delivery"]},
                  {"key":"newborn","name":"Newborn","formTypes":["nb"],
                   "eligibility":{"clinicalWorkflow":"maternal","subModule":"mother"}},
                  {"key":"tb","name":"TB","formTypes":["tb"],"eligibility":{"clinicalWorkflow":"maternal"}}
                ]}""");
        assertEquals("mother", list.get(0).ages().subModule());
        assertEquals(List.of("newborn"), list.get(0).ages().sharedKeys());
        assertEquals(List.of("MCH"), list.get(1).ages().sharedNames());
        assertTrue(list.get(2).ages().sharedKeys().isEmpty(), "another sub-module is other rows");
        assertEquals(List.of("Hidden for {revisitDays} after a visit."), list.get(0).appRules());
        assertEquals(List.of("Days since delivery"), list.get(0).appInputs());
        assertTrue(list.get(1).appRules().isEmpty());
    }

    @Test
    void aBadAgeRuleOrAppRuleTextIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"a\"],\"eligibility\":{}}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"a\"],\"eligibility\":{\"clinicalWorkflow\":\"x\",\"subModule\":1}}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"a\"],\"appRules\":\"text\"}]}"));
        assertThrows(IllegalArgumentException.class, () -> SeededCatalog.parse(
                "{\"workflows\":[{\"key\":\"a\",\"formTypes\":[\"a\"],\"appInputs\":[\" \"]}]}"));
    }
}

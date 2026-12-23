package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** UHIS-3825: what a facility's phones get of a workflow manifest. */
class FacilityManifestFilterTest {

    private static final Map<String, Object> MANIFEST = Map.of(
            "slug", "rmnch",
            "dashboard", Map.of("group", "RMNCH", "cardIds", List.of("anc", "pnc_within_72_hours", "child_visit")),
            "listFilters", List.of("PREGNANT_WOMEN", "POSTNATAL_CARE_MOTHERS", "CHILDREN_UNDER_TWO_YEARS"),
            "linkedItems", List.of(
                    item("kpi.anc", "KPI", "anc"),
                    item("kpi.pnc", "KPI", "pnc_within_72_hours"),
                    item("service.anc", "SERVICE", "PREGNANT_WOMEN"),
                    item("service.registration", "SERVICE", "PREGNANT_WOMEN"),
                    item("service.pnc", "SERVICE", "POSTNATAL_CARE_MOTHERS")));

    private static Map<String, Object> item(String key, String type, String id) {
        return Map.of("key", key, "type", type, "name", key, "ids", List.of(id));
    }

    private static Object cards(Map<String, Object> manifest) {
        return ((Map<?, ?>) manifest.get("dashboard")).get("cardIds");
    }

    @Test
    void withNothingUncheckedPhonesGetTheManifestAsBefore() {
        Map<String, Object> sent = FacilityManifestFilter.apply(MANIFEST, List.of());

        assertFalse(sent.containsKey("linkedItems"));
        assertEquals(MANIFEST.get("dashboard"), sent.get("dashboard"));
        assertEquals(MANIFEST.get("listFilters"), sent.get("listFilters"));
        assertEquals("rmnch", sent.get("slug"));
    }

    @Test
    void anUncheckedKpiTakesOutOnlyItsCards() {
        Map<String, Object> sent = FacilityManifestFilter.apply(MANIFEST, List.of("kpi.pnc"));

        assertEquals(List.of("anc", "child_visit"), cards(sent));
        assertEquals("RMNCH", ((Map<?, ?>) sent.get("dashboard")).get("group"));
        assertEquals(MANIFEST.get("listFilters"), sent.get("listFilters"));
    }

    private static final Map<String, Object> NCD = Map.of(
            "slug", "ncd",
            "dashboard", Map.of("group", "NCD", "cardIds", List.of("linked_to_care", "tele_total_calls", "tele_total_l2c")),
            "listFilters", List.of("NCD"),
            "linkedItems", List.of(
                    item("ncd.kpi.linkage", "KPI", "linked_to_care"),
                    item("ncd.service", "SERVICE", "NCD"),
                    Map.of("key", "ncd.kpi.telesupport", "type", "KPI", "name", "Tele support KPIs",
                            "dependsOn", "ncd.service", "ids", List.of("tele_total_calls", "tele_total_l2c"))));

    @Test
    void aKpiWhoseServiceRecipientIsUncheckedLosesItsCardsToo() {
        Map<String, Object> sent = FacilityManifestFilter.apply(NCD, List.of("ncd.service"));

        assertEquals(List.of("linked_to_care"), cards(sent));
        assertEquals(List.of(), sent.get("listFilters"));
    }

    @Test
    void aKpiWithItsServiceRecipientCheckedKeepsItsCards() {
        Map<String, Object> sent = FacilityManifestFilter.apply(NCD, List.of("ncd.kpi.linkage"));

        assertEquals(List.of("tele_total_calls", "tele_total_l2c"), cards(sent));
        assertEquals(List.of("NCD"), sent.get("listFilters"));
    }

    @Test
    void anUncheckedTeleSupportKpiTakesOutOnlyItsCards() {
        Map<String, Object> sent = FacilityManifestFilter.apply(NCD, List.of("ncd.kpi.telesupport"));

        assertEquals(List.of("linked_to_care"), cards(sent));
        assertEquals(List.of("NCD"), sent.get("listFilters"));
    }

    @Test
    void anUncheckedServiceRecipientTakesOutOnlyItsLists() {
        Map<String, Object> sent = FacilityManifestFilter.apply(MANIFEST, List.of("service.pnc"));

        assertEquals(List.of("PREGNANT_WOMEN", "CHILDREN_UNDER_TWO_YEARS"), sent.get("listFilters"));
        assertEquals(MANIFEST.get("dashboard"), sent.get("dashboard"));
    }

    @Test
    void aListTwoItemsShareStaysUntilBothAreUnchecked() {
        assertTrue(((List<?>) FacilityManifestFilter.apply(MANIFEST, List.of("service.anc")).get("listFilters"))
                .contains("PREGNANT_WOMEN"));
        assertFalse(((List<?>) FacilityManifestFilter.apply(MANIFEST, List.of("service.anc", "service.registration"))
                .get("listFilters")).contains("PREGNANT_WOMEN"));
    }

    @Test
    void theStoredManifestIsNotChanged() {
        FacilityManifestFilter.apply(MANIFEST, List.of("kpi.anc", "kpi.pnc"));

        assertEquals(List.of("anc", "pnc_within_72_hours", "child_visit"), cards(MANIFEST));
    }

    @Test
    void aManifestWithoutLinkedItemsIsReturnedAsItIs() {
        Map<String, Object> plain = Map.of("slug", "other_services");
        assertSame(plain, FacilityManifestFilter.apply(plain, List.of("kpi.anc")));
    }

    private static final Map<String, Object> MOVED = Map.of(
            "slug", "rmnch",
            "listFilters", List.of("CHILDREN_UNDER_TWO_YEARS", "PREGNANT_WOMEN"),
            "whenBuilderOn", Map.of("listFilters", List.of("PREGNANT_WOMEN")),
            "linkedItems", List.of(item("service.anc", "SERVICE", "PREGNANT_WOMEN")));

    @Test
    void withTheBuilderOffPhonesGetTheValuesFromBeforeTheBuilder() {
        Map<String, Object> sent = FacilityManifestFilter.apply(MOVED, List.of("service.anc"), false);

        assertEquals(List.of("CHILDREN_UNDER_TWO_YEARS", "PREGNANT_WOMEN"), sent.get("listFilters"));
        assertFalse(sent.containsKey("whenBuilderOn"));
        assertFalse(sent.containsKey("linkedItems"));
    }

    @Test
    void withTheBuilderOnTheWhenBuilderOnValuesAreUsedAndThenFiltered() {
        assertEquals(List.of("PREGNANT_WOMEN"), FacilityManifestFilter.apply(MOVED, List.of(), true).get("listFilters"));
        Map<String, Object> sent = FacilityManifestFilter.apply(MOVED, List.of("service.anc"), true);

        assertEquals(List.of(), sent.get("listFilters"));
        assertFalse(sent.containsKey("whenBuilderOn"));
    }

    @Test
    void aManifestWithOnlyWhenBuilderOnIsHandledToo() {
        Map<String, Object> manifest = Map.of("slug", "pregnancyOutcome", "listFilters", List.of(),
                "whenBuilderOn", Map.of("listFilters", List.of("CHILDREN_UNDER_TWO_YEARS")));

        assertEquals(List.of(), FacilityManifestFilter.apply(manifest, List.of(), false).get("listFilters"));
        assertEquals(List.of("CHILDREN_UNDER_TWO_YEARS"),
                FacilityManifestFilter.apply(manifest, List.of(), true).get("listFilters"));
        assertFalse(FacilityManifestFilter.apply(manifest, List.of(), true).containsKey("whenBuilderOn"));
    }
}

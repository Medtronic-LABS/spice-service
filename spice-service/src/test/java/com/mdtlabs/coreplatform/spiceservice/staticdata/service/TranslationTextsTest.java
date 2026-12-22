package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class TranslationTextsTest {

    private static final String CATARACT = "{\"formLayout\":["
            + "{\"id\":\"eye\",\"viewType\":\"CardView\",\"title\":\"Eye examination\"},"
            + "{\"id\":\"referralInformation\",\"viewType\":\"CardView\",\"title\":\"Referral Information\"},"
            + "{\"id\":\"seen\",\"family\":\"eye\",\"viewType\":\"EditText\",\"title\":\"Cataract seen?\",\"orderId\":1},"
            + "{\"id\":\"referredTo\",\"family\":\"referralInformation\",\"viewType\":\"EditText\",\"title\":\"Referred to\","
            + "\"titleCulture\":\"রেফার\",\"orderId\":1}]}";

    @Test
    void theWorkflowsViewOnlySectionIsLeftOutOfTranslations() throws Exception {
        List<String> keys = TranslationTexts.of("cataract", new ObjectMapper().readTree(CATARACT),
                        List.of("referralInformation")).stream().map(TranslationTexts.Text::key).toList();

        assertEquals(List.of("cataract|eye|title", "cataract|seen|title"), keys);
    }

    @Test
    void withoutViewOnlySectionsEveryTextIsListed() throws Exception {
        List<String> keys = TranslationTexts.of("cataract", new ObjectMapper().readTree(CATARACT)).stream()
                .map(TranslationTexts.Text::key).toList();

        assertEquals(List.of("cataract|eye|title", "cataract|seen|title", "cataract|referralInformation|title",
                "cataract|referredTo|title"), keys);
    }

    private static final String NCD = "{\"formLayout\":["
            + "{\"id\":\"history\",\"viewType\":\"CardView\",\"title\":\"History\"},"
            + "{\"id\":\"vitals\",\"viewType\":\"CardView\",\"title\":\"Vitals\"},"
            + "{\"id\":\"smoker\",\"family\":\"history\",\"viewType\":\"EditText\",\"title\":\"Smoker?\",\"visit\":\"FIRST\"},"
            + "{\"id\":\"meds\",\"family\":\"history\",\"viewType\":\"EditText\",\"title\":\"Medicines\",\"visit\":\"FOLLOW_UP\"},"
            + "{\"id\":\"bp\",\"family\":\"vitals\",\"viewType\":\"EditText\",\"title\":\"BP\"},"
            + "{\"id\":\"bmi\",\"family\":\"vitals\",\"viewType\":\"EditText\",\"title\":\"BMI\",\"visit\":\"FIRST\"}]}";

    private static final java.util.Map<String, String> TABS = java.util.Map.of("FIRST", "Screening", "FOLLOW_UP", "Follow-up");

    /** UHIS-3832, PRD UC-05: Where (visit › section). */
    @Test
    void eachTextIsPlacedInItsVisitTab() throws Exception {
        tools.jackson.databind.JsonNode form = new ObjectMapper().readTree(NCD);
        java.util.Map<String, String> labels = TranslationTexts.visitLabels(form, TABS);

        assertEquals("Screening", labels.get("smoker"));
        assertEquals("Follow-up", labels.get("meds"));
        assertEquals(TranslationTexts.EVERY_VISIT, labels.get("bp"));
        assertEquals(TranslationTexts.EVERY_VISIT, labels.get("history"), "a section with questions of both visits");
        assertEquals(TranslationTexts.EVERY_VISIT, labels.get("vitals"), "a section with a question of every visit");

        TranslationTexts.Text smoker = TranslationTexts.of("ncd", form).stream()
                .filter(t -> t.fieldId().equals("smoker")).findFirst().orElseThrow();
        assertEquals("Screening › " + smoker.where(), TranslationTexts.withVisit(smoker, labels).where());
    }

    @Test
    void withoutTabsOrMarksTextsKeepTheirPlace() throws Exception {
        tools.jackson.databind.JsonNode form = new ObjectMapper().readTree(NCD);
        assertEquals(java.util.Map.of(), TranslationTexts.visitLabels(form, java.util.Map.of()));
        assertEquals(java.util.Map.of(), TranslationTexts.visitLabels(new ObjectMapper().readTree(CATARACT), TABS));

        TranslationTexts.Text eye = TranslationTexts.of("cataract", new ObjectMapper().readTree(CATARACT)).get(0);
        assertEquals(eye, TranslationTexts.withVisit(eye, java.util.Map.of()));
    }

    /** Any number of tabs: a question marked with several visits is placed in those tabs, named in tab order. */
    @Test
    void aQuestionOfSeveralVisitsIsPlacedInThoseTabs() throws Exception {
        tools.jackson.databind.JsonNode form = new ObjectMapper().readTree("{\"formLayout\":["
                + "{\"id\":\"s\",\"viewType\":\"CardView\",\"title\":\"S\"},"
                + "{\"id\":\"height\",\"family\":\"s\",\"viewType\":\"EditText\",\"title\":\"Height\",\"visit\":\"V1\"},"
                + "{\"id\":\"fundal\",\"family\":\"s\",\"viewType\":\"EditText\",\"title\":\"Fundal\",\"visit\":[\"V3\",\"V2\"]},"
                + "{\"id\":\"all\",\"family\":\"s\",\"viewType\":\"EditText\",\"title\":\"All\","
                + "\"visit\":[\"V1\",\"V2\",\"V3\",\"V4\"]},"
                + "{\"id\":\"bp\",\"family\":\"s\",\"viewType\":\"EditText\",\"title\":\"BP\"}]}");
        java.util.Map<String, String> tabs = new java.util.LinkedHashMap<>();
        tabs.put("V1", "Visit 1");
        tabs.put("V2", "Visit 2");
        tabs.put("V3", "Visit 3");
        tabs.put("V4", "Visit 4");

        java.util.Map<String, String> labels = TranslationTexts.visitLabels(form, tabs);

        assertEquals("Visit 1", labels.get("height"));
        assertEquals("Visit 2, Visit 3", labels.get("fundal"));
        assertEquals(TranslationTexts.EVERY_VISIT, labels.get("all"), "marked with every tab");
        assertEquals(TranslationTexts.EVERY_VISIT, labels.get("bp"));
    }
}

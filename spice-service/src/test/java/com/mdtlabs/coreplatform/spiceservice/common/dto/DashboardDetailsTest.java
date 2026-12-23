package com.mdtlabs.coreplatform.spiceservice.common.dto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DashboardDetailsTest {

    @Test
    void encounterCountsRoundTrip() {
        DashboardDetails details = new DashboardDetails();
        details.setRegistered(12);
        details.setMedicalReview(4);

        Assertions.assertEquals(12, details.getRegistered());
        Assertions.assertEquals(4, details.getMedicalReview());
        Assertions.assertEquals(0, details.getScreened());
    }

    @Test
    void diagnosisCountsRoundTripAndDefaultToZero() {
        DashboardDetails details = new DashboardDetails();
        Assertions.assertEquals(0L, details.getHypertensionOnly());
        Assertions.assertEquals(0L, details.getDiabetesOnly());
        Assertions.assertEquals(0L, details.getHypertensionAndDiabetes());

        details.setHypertensionOnly(15L);
        details.setDiabetesOnly(10L);
        details.setHypertensionAndDiabetes(5L);

        Assertions.assertEquals(15L, details.getHypertensionOnly());
        Assertions.assertEquals(10L, details.getDiabetesOnly());
        Assertions.assertEquals(5L, details.getHypertensionAndDiabetes());
    }

    @Test
    void diagnosisCountsAreSerializedUnderTheirApiNames() throws Exception {
        DashboardDetails details = new DashboardDetails();
        details.setHypertensionOnly(15L);
        details.setDiabetesOnly(10L);
        details.setHypertensionAndDiabetes(5L);

        JsonNode json = JsonMapper.builder().build().valueToTree(details);

        Assertions.assertEquals(15, json.get("hypertensionOnly").asLong());
        Assertions.assertEquals(10, json.get("diabetesOnly").asLong());
        Assertions.assertEquals(5, json.get("hypertensionAndDiabetes").asLong());
        Assertions.assertFalse(json.has("bothConditions"));
    }

    @Test
    void unavailableDiagnosisCountsAreSerializedAsExplicitNullNotZeroOrOmitted() throws Exception {
        DashboardDetails details = new DashboardDetails();
        details.setRegistered(7);
        details.setHypertensionOnly(null);
        details.setDiabetesOnly(null);
        details.setHypertensionAndDiabetes(null);

        JsonNode json = JsonMapper.builder().build().valueToTree(details);

        Assertions.assertTrue(json.has("hypertensionOnly") && json.get("hypertensionOnly").isNull());
        Assertions.assertTrue(json.has("diabetesOnly") && json.get("diabetesOnly").isNull());
        Assertions.assertTrue(json.has("hypertensionAndDiabetes") && json.get("hypertensionAndDiabetes").isNull());
        Assertions.assertEquals(7, json.get("registered").asLong());
    }

    @Test
    void genuineZeroDiagnosisCountsRemainNumericZero() throws Exception {
        DashboardDetails details = new DashboardDetails();
        details.setHypertensionOnly(0L);
        details.setDiabetesOnly(0L);
        details.setHypertensionAndDiabetes(0L);

        JsonNode json = JsonMapper.builder().build().valueToTree(details);

        Assertions.assertTrue(json.get("hypertensionOnly").isNumber());
        Assertions.assertEquals(0, json.get("hypertensionOnly").asLong());
        Assertions.assertEquals(0, json.get("diabetesOnly").asLong());
        Assertions.assertEquals(0, json.get("hypertensionAndDiabetes").asLong());
    }

    @Test
    void kpisAreSerializedAsAListOfLabelledCards() {
        DashboardDetails details = new DashboardDetails();
        details.setKpis(java.util.List.of(new DashboardKpiDTO("total_calls", "Total Calls", "মোট কল", "50")));

        JsonNode json = JsonMapper.builder().build().valueToTree(details);

        Assertions.assertEquals("total_calls", json.get("kpis").get(0).get("key").asString());
        Assertions.assertEquals("50", json.get("kpis").get(0).get("value").asString());
    }

    @Test
    void kpisAreNullUntilSet() {
        Assertions.assertNull(new DashboardDetails().getKpis());
    }

    @Test
    void equalityIncludesTheInheritedKpis() {
        DashboardDetails withKpis = new DashboardDetails();
        withKpis.setRegistered(3);
        withKpis.setKpis(java.util.List.of(new DashboardKpiDTO("registered", "Registered", "নিবন্ধিত", "3")));
        DashboardDetails withoutKpis = new DashboardDetails();
        withoutKpis.setRegistered(3);

        Assertions.assertNotEquals(withKpis, withoutKpis);
        withoutKpis.setKpis(withKpis.getKpis());
        Assertions.assertEquals(withKpis, withoutKpis);
        Assertions.assertEquals(withKpis.hashCode(), withoutKpis.hashCode());
        Assertions.assertTrue(withKpis.toString().contains("kpis="));
    }

    @Test
    void fieldsKeepTheOldOrderWithKpisLastEvenWhenTheMapperSortsAlphabetically() throws Exception {
        DashboardDetails details = new DashboardDetails();
        details.setKpis(java.util.List.of(new DashboardKpiDTO("medical_review", "Follow-up", "ফলো-আপ", "4")));
        JsonMapper sortingMapper = JsonMapper.builder()
                .enable(tools.jackson.databind.MapperFeature.SORT_PROPERTIES_ALPHABETICALLY).build();

        JsonNode json = sortingMapper.valueToTree(details);

        Assertions.assertEquals(java.util.List.of("screened", "assessed", "registered", "referred", "dispensed",
                "investigated", "nutritionistLifestyleCount", "psychologicalNotesCount", "medicalReview",
                "hypertensionOnly", "diabetesOnly", "hypertensionAndDiabetes", "kpis"),
                java.util.List.copyOf(json.propertyNames()));
        Assertions.assertEquals(java.util.List.of("key", "en", "bn", "value"),
                java.util.List.copyOf(json.get("kpis").get(0).propertyNames()));
    }
}

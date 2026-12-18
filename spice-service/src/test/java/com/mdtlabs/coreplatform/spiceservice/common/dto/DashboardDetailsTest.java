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
}

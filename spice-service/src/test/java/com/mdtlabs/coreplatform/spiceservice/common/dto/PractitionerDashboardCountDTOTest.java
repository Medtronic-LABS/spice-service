package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Set;
import tools.jackson.databind.json.JsonMapper;
import java.util.TreeSet;

import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the PO/FO dashboard response contract. Consumers key off these exact JSON names, and they must
 * match fhir-mapper's {@code PractitionerDashboardCountDTO} or the Feign response silently loses fields.
 */
class PractitionerDashboardCountDTOTest {

    @Test
    void serializesTheAgreedFieldNames() {
        JsonNode json = JsonMapper.builder().build().valueToTree(new PractitionerDashboardCountDTO());

        Set<String> fieldNames = new TreeSet<>();
        json.propertyNames().forEach(fieldNames::add);

        Assertions.assertEquals(new TreeSet<>(Set.of(
                "ncdScreening", "ncdReferred", "ncdFollowUpAssessment", "totalNcdServices", "linkedToCare",
                "totalEyeScreening", "glassesSold", "cataractScreening", "ncdServicesInCataractCamp",
                "patientsReferredForOperation")), fieldNames);
    }
}

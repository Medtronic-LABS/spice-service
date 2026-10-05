package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Set;
import java.util.TreeSet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the PO/FO dashboard response contract. Consumers key off these exact JSON names, and they must
 * match fhir-mapper's {@code PractitionerDashboardCountDTO} or the Feign response silently loses fields.
 */
class PractitionerDashboardCountDTOTest {

    @Test
    void serializesTheAgreedFieldNames() {
        JsonNode json = new ObjectMapper().valueToTree(new PractitionerDashboardCountDTO());

        Set<String> fieldNames = new TreeSet<>();
        json.fieldNames().forEachRemaining(fieldNames::add);

        Assertions.assertEquals(new TreeSet<>(Set.of(
                "ncdScreening", "ncdReferred", "ncdFollowUpAssessment", "totalNcdServices", "linkedToCare",
                "totalEyeScreening", "glassesSold", "cataractScreening", "ncdServicesInCataractCamp",
                "patientsReferredForOperation")), fieldNames);
    }
}

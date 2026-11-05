package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Set;
import java.util.TreeSet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the SK dashboard response contract. This DTO is deserialized from fhir-mapper, so the JSON
 * names must match that service or the pregnant-women card is silently dropped.
 */
class SkDashboardServiceCountDTOTest {

    @Test
    void serializesTheAgreedFieldNames() {
        JsonNode json = new ObjectMapper().valueToTree(new SkDashboardServiceCountDTO());

        Set<String> fieldNames = new TreeSet<>();
        json.fieldNames().forEachRemaining(fieldNames::add);

        Assertions.assertEquals(new TreeSet<>(Set.of(
                "userId", "ssId", "startDate", "endDate",
                "pregnancyRegistration", "ancServices", "pwRegisteredWithIn3AndReceivedAnc",
                "threeOrMoreAncServices", "pregnancyOutcome", "pncWithin72Hours", "pncAfter72Hours",
                "highriskPregnantWomen",
                "under2childrenCounselled", "houseHoldsRegistered", "familyPlanningCounselled",
                "ncdScreening", "ncdReferred", "ncdFollowUpAssessment", "totalNcdServices", "linkedToCare",
                "eyeCareCount", "cataractCount", "glassesSold", "otherServices",
                "ncdServicesInCataractCampCount", "patientsReferredForOperationCount")), fieldNames);
        Assertions.assertFalse(fieldNames.contains("pregnancyWomenIdentifiedLessThan4MonthsAndGotAnc"));
        Assertions.assertFalse(fieldNames.contains("pncServices"));
    }
}

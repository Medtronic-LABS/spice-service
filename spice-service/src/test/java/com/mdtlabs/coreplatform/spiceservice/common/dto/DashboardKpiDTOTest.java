package com.mdtlabs.coreplatform.spiceservice.common.dto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DashboardKpiDTOTest {

    @Test
    void isSerializedWithKeyLabelsAndValue() {
        JsonNode json = JsonMapper.builder().build().valueToTree(new DashboardKpiDTO("total_calls", "Total Calls", "মোট কল", "50"));

        Assertions.assertEquals("total_calls", json.get("key").asString());
        Assertions.assertEquals("Total Calls", json.get("en").asString());
        Assertions.assertEquals("মোট কল", json.get("bn").asString());
        Assertions.assertTrue(json.get("value").isString());
        Assertions.assertEquals("50", json.get("value").asString());
    }

    @Test
    void unavailableValueIsWrittenAsNullEvenWhenNullsAreOmitted() {
        JsonMapper mapper = JsonMapper.builder()
                .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL))
                .build();

        JsonNode json = mapper.valueToTree(new DashboardKpiDTO("total_calls", "Total Calls", "মোট কল", null));

        Assertions.assertTrue(json.has("value"));
        Assertions.assertTrue(json.get("value").isNull());
    }
}

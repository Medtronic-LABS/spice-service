package com.mdtlabs.coreplatform.spiceservice.common.dto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

class TeleSupportDashboardRequestDTOTest {

    @Test
    void isSerializedAsTheCfrRequestBodyWithoutAUserId() {
        JsonNode json = JsonMapper.builder().build().valueToTree(new TeleSupportDashboardRequestDTO("2026-11-01", "2026-11-19"));

        Assertions.assertEquals("2026-11-01", json.get("startDate").asString());
        Assertions.assertEquals("2026-11-19", json.get("endDate").asString());
        Assertions.assertEquals(2, json.size());
    }

    @Test
    void heAndTeleCounsellorFiltersAreSentAsAnArrayAndAString() {
        TeleSupportDashboardRequestDTO request = new TeleSupportDashboardRequestDTO("2026-12-01", "2026-12-22");
        request.setUpazilaIds(List.of(1L, 2L));
        request.setFollowUpType("OVERDUE");

        JsonNode json = JsonMapper.builder().build().valueToTree(request);

        Assertions.assertTrue(json.get("upazilaIds").isArray());
        Assertions.assertEquals(List.of(1L, 2L), List.of(json.get("upazilaIds").get(0).asLong(),
                json.get("upazilaIds").get(1).asLong()));
        Assertions.assertEquals("OVERDUE", json.get("followUpType").asString());
        Assertions.assertEquals(4, json.size());
    }

    @Test
    void anEmptyUpazilaListIsStillSent() {
        TeleSupportDashboardRequestDTO request = new TeleSupportDashboardRequestDTO("2026-12-01", "2026-12-22");
        request.setUpazilaIds(List.of());

        JsonNode json = JsonMapper.builder().build().valueToTree(request);

        Assertions.assertEquals(0, json.get("upazilaIds").size());
        Assertions.assertFalse(json.has("followUpType"));
    }
}

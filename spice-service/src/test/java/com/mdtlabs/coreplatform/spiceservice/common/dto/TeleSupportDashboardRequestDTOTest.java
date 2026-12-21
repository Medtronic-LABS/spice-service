package com.mdtlabs.coreplatform.spiceservice.common.dto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class TeleSupportDashboardRequestDTOTest {

    @Test
    void isSerializedAsTheCfrRequestBodyWithoutAUserId() {
        JsonNode json = JsonMapper.builder().build().valueToTree(new TeleSupportDashboardRequestDTO("2026-11-01", "2026-11-19"));

        Assertions.assertEquals("2026-11-01", json.get("startDate").asString());
        Assertions.assertEquals("2026-11-19", json.get("endDate").asString());
        Assertions.assertEquals(2, json.size());
    }
}

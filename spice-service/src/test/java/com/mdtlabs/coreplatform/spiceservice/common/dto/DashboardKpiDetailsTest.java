package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DashboardKpiDetailsTest {

    private static final DashboardKpiDTO TOTAL_CALLS = new DashboardKpiDTO("total_calls", "Total Calls", "মোট কল", "120");

    @Test
    void serializesOnlyTheKpisWithoutAnyPatientCount() {
        JsonNode json = JsonMapper.builder().build().valueToTree(new DashboardKpiDetails(List.of(TOTAL_CALLS)));

        Assertions.assertEquals(List.of("kpis"), List.copyOf(json.propertyNames()));
        Assertions.assertEquals("total_calls", json.get("kpis").get(0).get("key").asString());
        Assertions.assertEquals("120", json.get("kpis").get(0).get("value").asString());
    }

    @Test
    void kpisAreNullUntilSet() {
        DashboardKpiDetails details = new DashboardKpiDetails();

        Assertions.assertNull(details.getKpis());
        details.setKpis(List.of(TOTAL_CALLS));
        Assertions.assertEquals(List.of(TOTAL_CALLS), details.getKpis());
    }

    @Test
    void equalWhenTheKpisAreEqual() {
        Assertions.assertEquals(new DashboardKpiDetails(List.of(TOTAL_CALLS)), new DashboardKpiDetails(List.of(TOTAL_CALLS)));
        Assertions.assertNotEquals(new DashboardKpiDetails(List.of(TOTAL_CALLS)), new DashboardKpiDetails(List.of()));
    }
}

package com.mdtlabs.coreplatform.spiceservice.common.enumeration;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDTO;

class DashboardKpiTest {

    @Test
    void everyKpiHasAUniqueKeyAndBothLabels() {
        Set<String> keys = new HashSet<>();
        for (DashboardKpi kpi : DashboardKpi.values()) {
            Assertions.assertTrue(keys.add(kpi.getKey()), kpi.getKey());
            Assertions.assertFalse(kpi.getEn().isBlank(), kpi.name());
            Assertions.assertFalse(kpi.getBn().isBlank(), kpi.name());
        }
    }

    @Test
    void dashboardCountsComeFirstThenTheNineTeleSupportKpisInTicketOrder() {
        Assertions.assertEquals(
                java.util.List.of("medical_review", "registered", "hypertension_only", "diabetes_only",
                        "hypertension_and_diabetes", "total_calls", "successful_calls", "unsuccessful_calls",
                        "agreed_to_visit_uhc", "not_agreed_to_visit_uhc", "current_tele_l2c", "total_tele_l2c",
                        "average_call_duration", "average_calls_per_day"),
                Arrays.stream(DashboardKpi.values()).map(DashboardKpi::getKey).toList());
    }

    @Test
    void withValueBuildsTheCard() {
        Assertions.assertEquals(new DashboardKpiDTO("successful_calls", "Successful Calls", "সফল কল", "30"),
                DashboardKpi.SUCCESSFUL_CALLS.withValue("30"));
        Assertions.assertNull(DashboardKpi.TOTAL_CALLS.withValue(null).getValue());
    }
}

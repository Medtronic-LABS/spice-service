package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.math.BigDecimal;

import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class TeleSupportDashboardCountDTOTest {

    @Test
    void readsTheCfrEntityAndIgnoresUnknownFields() throws Exception {
        String json = """
                {"totalCalls":120,"successfulCalls":90,"unsuccessfulCalls":30,"agreedToVisitUhc":60,
                 "notAgreedToVisitUhc":25,"currentTeleL2c":18,"totalTeleL2c":31,"averageCallDuration":"03:24",
                 "averageCallsPerDay":7.50,"someFutureKpi":1}""";

        TeleSupportDashboardCountDTO counts = JsonMapper.builder().build().readValue(json, TeleSupportDashboardCountDTO.class);

        Assertions.assertEquals(120, counts.getTotalCalls());
        Assertions.assertEquals(90, counts.getSuccessfulCalls());
        Assertions.assertEquals(30, counts.getUnsuccessfulCalls());
        Assertions.assertEquals(60, counts.getAgreedToVisitUhc());
        Assertions.assertEquals(25, counts.getNotAgreedToVisitUhc());
        Assertions.assertEquals(18, counts.getCurrentTeleL2c());
        Assertions.assertEquals(31, counts.getTotalTeleL2c());
        Assertions.assertEquals("03:24", counts.getAverageCallDuration());
        Assertions.assertEquals(new BigDecimal("7.50"), counts.getAverageCallsPerDay());
    }
}

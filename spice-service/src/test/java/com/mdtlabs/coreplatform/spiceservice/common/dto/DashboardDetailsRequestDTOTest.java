package com.mdtlabs.coreplatform.spiceservice.common.dto;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

class DashboardDetailsRequestDTOTest {

    @Test
    void userIdRoundTripsForTheEncounterDashboard() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setUserId("502713");

        Assertions.assertEquals("502713", request.getUserId());
    }

    @Test
    void villageScopeIsNullUntilTheScreeningServiceResolvesIt() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        Assertions.assertNull(request.getVillageIds());

        request.setVillageIds(List.of(11L, 22L));

        Assertions.assertEquals(List.of(11L, 22L), request.getVillageIds());
    }
}

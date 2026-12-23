package com.mdtlabs.coreplatform.spiceservice.common.dto;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.OffsetDateTime;
import java.util.Arrays;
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

    /** The mobile request for the HE / TeleCounsellor dashboard, read like Spring Boot reads it (unknown fields ignored). */
    @Test
    void mobileRequestBindsTheUpazilaArrayAndTheFollowUpType() {
        String json = """
                {
                  "customDate": {
                    "endDate": "2026-12-22T23:59:59+00:00",
                    "startDate": "2026-12-01T00:00:00+00:00"
                  },
                  "followUpType": "OVERDUE",
                  "tenantId": 12,
                  "upazilaIds": [1, null, 1, 2],
                  "userId": "821672"
                }""";

        DashboardDetailsRequestDTO request = mapper().readValue(json, DashboardDetailsRequestDTO.class);

        Assertions.assertEquals(Arrays.asList(1L, null, 1L, 2L), request.getUpazilaIds());
        Assertions.assertEquals("OVERDUE", request.getFollowUpType());
        Assertions.assertEquals("821672", request.getUserId());
        Assertions.assertEquals(OffsetDateTime.parse("2026-12-01T00:00:00Z"), request.getCustomDate().get("startDate"));
        Assertions.assertEquals(OffsetDateTime.parse("2026-12-22T23:59:59Z"), request.getCustomDate().get("endDate"));
    }

    @Test
    void requestWithoutTheNewFieldsLeavesThemNull() {
        DashboardDetailsRequestDTO request = mapper().readValue("""
                {"userId": "821672", "upazilaIds": []}""", DashboardDetailsRequestDTO.class);

        Assertions.assertEquals(List.of(), request.getUpazilaIds());
        Assertions.assertNull(request.getFollowUpType());
        Assertions.assertNull(new DashboardDetailsRequestDTO().getUpazilaIds());
    }

    private static JsonMapper mapper() {
        return JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
    }
}

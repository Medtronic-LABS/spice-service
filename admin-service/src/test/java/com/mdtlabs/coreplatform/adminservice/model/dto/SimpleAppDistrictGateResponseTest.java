package com.mdtlabs.coreplatform.adminservice.model.dto;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The JSON shape of a district gate: snake_case names, change fields only when set.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
class SimpleAppDistrictGateResponseTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void aChangeAnswer_carriesChangedAndReleasedRows() throws Exception {
        String json = mapper.writeValueAsString(new SimpleAppDistrictGateResponse(47, "KHULNA", "LIVE", true, "admin", "go", "t",
                "2026-11-20T18:00:00Z", "admin", "export", "t2", true, 5));
        assertThat(json).contains("\"partition_id\":47", "\"district_code\":\"KHULNA\"", "\"changed\":true", "\"released_rows\":5",
                "\"updated_by\":\"admin\"", "\"updated_at\":\"t\"", "\"migration_cutoff\":\"2026-11-20T18:00:00Z\"",
                "\"cutoff_updated_by\":\"admin\"", "\"cutoff_reason\":\"export\"", "\"cutoff_updated_at\":\"t2\"");
    }

    @Test
    void aReadAnswer_leavesOutWhatIsNotSet() throws Exception {
        String json = mapper.writeValueAsString(new SimpleAppDistrictGateResponse(33, null, "HOLD", false, null, null, null, null, null, null, null,
                null, null));
        assertThat(json).isEqualTo("{\"partition_id\":33,\"mode\":\"HOLD\",\"configured\":false}");
    }
}

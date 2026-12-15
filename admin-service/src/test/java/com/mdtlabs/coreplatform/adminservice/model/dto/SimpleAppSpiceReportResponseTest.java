package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppSpiceReportResponseTest {

    @Test
    void theReportIsSnakeCase() throws Exception {
        SimpleAppSpiceReportResponse report = new SimpleAppSpiceReportResponse(49, "Kurigram",
                Map.of("INVALID:NO_MATCH", 1L), "INVALID", "NO_MATCH", 0, 100,
                List.of(new SimpleAppSpiceReportResponse.Row(5, "271", null, null, "INVALID", "NO_MATCH", "no facility named X", "t")));

        String json = new ObjectMapper().writeValueAsString(report);

        assertThat(json).doesNotContain("loaded_at", "loaded_by").contains("\"status_counts\":{\"INVALID:NO_MATCH\":1}", "\"error_code\":\"NO_MATCH\"",
                "\"mapping_id\":5", "\"spice_id\":\"271\"", "\"uhis_fhir_id\":null", "\"simpleapp_id\":null", "\"mapping_status\":\"INVALID\"",
                "\"error_message\"", "\"updated_at\":\"t\"");
    }
}

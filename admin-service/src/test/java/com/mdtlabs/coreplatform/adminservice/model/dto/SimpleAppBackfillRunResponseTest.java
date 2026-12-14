package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppBackfillRunResponseTest {

    @Test
    void serialisesWithSnakeCaseNames() {
        JsonNode json = new ObjectMapper().valueToTree(new SimpleAppBackfillRunResponse(12, 27, List.of("Condition", "Patient"), "REQUESTED", 500,
                0, "superuser", "go-live", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, null, "2026-11-30T10:00:00Z", "2026-11-30T10:00:00Z", null));

        assertThat(json.get("run_id").asLong()).isEqualTo(12);
        assertThat(json.get("partition_id").asInt()).isEqualTo(27);
        assertThat(json.get("resource_types").get(1).asText()).isEqualTo("Patient");
        assertThat(json.get("status").asText()).isEqualTo("REQUESTED");
        assertThat(json.has("held_by_district")).isTrue();
        assertThat(json.get("finished_at").isNull()).isTrue();
    }
}

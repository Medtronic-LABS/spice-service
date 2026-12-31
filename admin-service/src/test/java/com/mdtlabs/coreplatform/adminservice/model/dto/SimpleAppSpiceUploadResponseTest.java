package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppSpiceUploadResponseTest {

    @Test
    void theAnswerIsSnakeCase_andTakesTheDistrictName() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SimpleAppSpiceUploadResponse answer = new SimpleAppSpiceUploadResponse(49, null, true, 1, Map.of("LINKED", 1L), Map.of(),
                List.of(new SimpleAppSpiceUploadResponse.Line(1, "92", "Patient/5", "NO_UHIS_PATIENT", null, "r", null)), 3, null)
                .withDistrict("Kurigram");

        String json = objectMapper.writeValueAsString(answer);

        assertThat(json).contains("\"partition_id\":49", "\"district\":\"Kurigram\"", "\"dry_run\":true", "\"record_count\":1",
                "\"outcome_counts\"", "\"warning_counts\"", "\"line_number\":1", "\"spice_id\":\"92\"", "\"uhis_id\"", "\"mapping_id\":null",
                "\"released_rows\":3");
        assertThat(json).as("an upload without a patient lookup keeps its old answer").doesNotContain("lookup");
        assertThat(objectMapper.readValue(json, SimpleAppSpiceUploadResponse.class)).isEqualTo(answer);
    }

    @Test
    void aPatientUpload_saysHowEachPatientWasLookedFor() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SimpleAppSpiceUploadResponse.Line line = new SimpleAppSpiceUploadResponse.Line(1, "92", "Patient/5", "LINKED", null, null, 7L)
                .withLookup("OFFLINE_SYNC_MATCH");
        SimpleAppSpiceUploadResponse answer = new SimpleAppSpiceUploadResponse(49, null, true, 1, Map.of("LINKED", 1L), Map.of(),
                List.of(line), null, Map.of("OFFLINE_SYNC_MATCH", 1L)).withDistrict("Kurigram");

        String json = objectMapper.writeValueAsString(answer);

        assertThat(json).contains("\"lookup_counts\":{\"OFFLINE_SYNC_MATCH\":1}", "\"lookup\":\"OFFLINE_SYNC_MATCH\"", "\"mapping_id\":7");
        assertThat(objectMapper.readValue(json, SimpleAppSpiceUploadResponse.class)).isEqualTo(answer);
    }
}

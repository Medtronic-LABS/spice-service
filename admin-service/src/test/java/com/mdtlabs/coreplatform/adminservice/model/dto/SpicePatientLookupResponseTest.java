package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Written with the field names fhir-mapper's SPICE lookup DTOs use (camel case), and read back. */
class SpicePatientLookupResponseTest {

    @Test
    void itMatchesFhirMappersJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpicePatientLookupResponse value = new SpicePatientLookupResponse(Map.of("43846", Set.of("600")), Map.of(),
                Map.of("43846", Set.of("501")));

        String json = objectMapper.writeValueAsString(value);

        assertThat(json).contains("\"patientIdsByBaseEntityId\"", "\"nationalIdsByPatientId\"", "\"memberIdsByBaseEntityId\"");
        assertThat(objectMapper.readValue(json, SpicePatientLookupResponse.class)).isEqualTo(value);
    }
}

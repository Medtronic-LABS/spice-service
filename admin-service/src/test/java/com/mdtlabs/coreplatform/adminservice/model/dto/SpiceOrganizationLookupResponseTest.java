package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Written with the field names fhir-mapper's SPICE lookup DTOs use (camel case), and read back. */
class SpiceOrganizationLookupResponseTest {

    @Test
    void itMatchesFhirMappersJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceOrganizationLookupResponse value = new SpiceOrganizationLookupResponse(Set.of("888341"));

        String json = objectMapper.writeValueAsString(value);

        assertThat(json).contains("\"liveOrganizationIds\":[\"888341\"]");
        assertThat(objectMapper.readValue(json, SpiceOrganizationLookupResponse.class)).isEqualTo(value);
    }
}

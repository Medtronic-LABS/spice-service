package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Written with the field names fhir-mapper's SPICE lookup DTOs use (camel case), and read back. */
class SpiceOrganizationLookupRequestTest {

    @Test
    void itMatchesFhirMappersJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceOrganizationLookupRequest value = new SpiceOrganizationLookupRequest(List.of("888341"));

        String json = objectMapper.writeValueAsString(value);

        assertThat(json).contains("\"organizationIds\":[\"888341\"]");
        assertThat(objectMapper.readValue(json, SpiceOrganizationLookupRequest.class)).isEqualTo(value);
    }
}

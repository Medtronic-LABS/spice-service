package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Written with the field names fhir-mapper's SPICE lookup DTOs use (camel case), and read back. */
class SpicePatientLookupRequestTest {

    @Test
    void itMatchesFhirMappersJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpicePatientLookupRequest value = new SpicePatientLookupRequest("49", List.of("43846"));

        String json = objectMapper.writeValueAsString(value);

        assertThat(json).contains("\"districtCode\":\"49\"");
        assertThat(objectMapper.readValue(json, SpicePatientLookupRequest.class)).isEqualTo(value);
    }
}

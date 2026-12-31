package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Written with the field names fhir-mapper's member lookup uses (camel case). */
class SpiceMemberLookupRequestTest {

    @Test
    void itMatchesFhirMappersJson() throws Exception {
        assertThat(new ObjectMapper().writeValueAsString(new SpiceMemberLookupRequest("49", List.of("501"))))
                .isEqualTo("{\"districtCode\":\"49\",\"memberIds\":[\"501\"]}");
    }
}

package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Read from the JSON fhir-mapper's member lookup writes (camel case). */
class SpiceMemberLookupResponseTest {

    @Test
    void itReadsFhirMappersJson() throws Exception {
        String json = "{\"members\":{\"501\":{\"active\":true,\"baseEntityIds\":[],\"patientIds\":[\"600\"]}},"
                + "\"nationalIdsByPatientId\":{\"600\":[\"4191964792\"]}}";

        assertThat(new ObjectMapper().readValue(json, SpiceMemberLookupResponse.class)).isEqualTo(new SpiceMemberLookupResponse(
                Map.of("501", new SpiceMemberLookupResponse.Member(true, Set.of(), Set.of("600"))), Map.of("600", Set.of("4191964792"))));
    }
}

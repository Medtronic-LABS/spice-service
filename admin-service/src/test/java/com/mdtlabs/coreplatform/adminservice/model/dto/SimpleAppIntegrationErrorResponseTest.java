package com.mdtlabs.coreplatform.adminservice.model.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class SimpleAppIntegrationErrorResponseTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void hasOneShape() {
        JsonNode json = mapper.valueToTree(SimpleAppIntegrationErrorResponse.of("CODE", "message", List.of("a")));

        assertFalse(json.get("success").asBoolean());
        assertEquals("CODE", json.get("error").get("code").asText());
        assertEquals("message", json.get("error").get("message").asText());
        assertEquals(1, json.get("error").get("details").size());
    }
}

package com.mdtlabs.coreplatform.adminservice.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class SimpleAppIntegrationExceptionTest {

    @Test
    void carriesStatusCodeMessageAndACopyOfTheDetails() {
        List<String> details = new ArrayList<>(List.of("one"));
        SimpleAppIntegrationException e = new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, "CODE", "message", details);
        details.add("later");

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertEquals("CODE", e.getCode());
        assertEquals("message", e.getMessage());
        assertEquals(List.of("one"), e.getDetails());
        List<String> carried = e.getDetails();
        assertThrows(UnsupportedOperationException.class, () -> carried.add("x"));
        assertTrue(new SimpleAppIntegrationException(HttpStatus.CONFLICT, "C", "m").getDetails().isEmpty());
    }
}

package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** A lost optimistic lock is answered with 409 and a reload message, not 500. */
class StaleWriteHandlerTest {

    @Test
    void aStaleWriteIsAConflictTheAdminCanReloadFrom() {
        ResponseEntity<Map<String, Object>> response = new StaleWriteHandler().handle();

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().get("errorCode"));
        assertEquals(false, response.getBody().get("status"));
        assertEquals(StaleWriteHandler.MESSAGE, response.getBody().get("message"));
    }
}

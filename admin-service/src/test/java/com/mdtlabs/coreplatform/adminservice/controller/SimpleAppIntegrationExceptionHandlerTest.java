package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mockStatic;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppIntegrationErrorResponse;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

class SimpleAppIntegrationExceptionHandlerTest {

    private final SimpleAppIntegrationExceptionHandler handler = new SimpleAppIntegrationExceptionHandler();

    @Test
    void aRefusalKeepsItsStatusCodeAndDetails() {
        ResponseEntity<SimpleAppIntegrationErrorResponse> response = handler.handle(
                new SimpleAppIntegrationException(HttpStatus.PAYLOAD_TOO_LARGE, "BATCH_TOO_LARGE", "too many", List.of("d")));

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertFalse(response.getBody().success());
        assertEquals("BATCH_TOO_LARGE", response.getBody().error().code());
        assertEquals(List.of("d"), response.getBody().error().details());
    }

    @Test
    void anUnexpectedFailure_isLoggedWithTheThrowable_soItsCauseIsKept() {
        IllegalStateException failure = new IllegalStateException("wrapped", new java.sql.SQLException("relation does not exist", "42P01"));

        try (MockedStatic<Logger> logger = mockStatic(Logger.class)) {
            handler.handleUnexpected(failure);

            logger.verify(() -> Logger.logError(contains("IllegalStateException"), same(failure)));
        }
    }

    @Test
    void anUnexpectedFailureIsAGeneric500() {
        ResponseEntity<SimpleAppIntegrationErrorResponse> response = handler.handleUnexpected(new IllegalStateException("1234567890123"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("INTERNAL_ERROR", response.getBody().error().code());
        assertFalse(response.getBody().error().message().contains("1234567890123"));
    }
}

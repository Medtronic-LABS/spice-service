package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Answers a lost optimistic lock with HTTP 409 instead of 500. Only {@code form_definition} rows (Workflow Builder
 * versions and drafts) carry a lock version in this service: a save, discard, publish or restore that read a row
 * before someone else changed it is refused, so the admin reloads and sees the other change instead of overwriting it.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class StaleWriteHandler {

    static final String MESSAGE = "Someone else changed this workflow at the same moment. Reload it and make your change again.";

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> handle() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dateTime", System.currentTimeMillis());
        body.put("status", false);
        body.put("errorCode", HttpStatus.CONFLICT.value());
        body.put("message", MESSAGE);
        body.put("exception", HttpStatus.CONFLICT.getReasonPhrase());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }
}

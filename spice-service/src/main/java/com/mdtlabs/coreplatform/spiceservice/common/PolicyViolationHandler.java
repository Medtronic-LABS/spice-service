package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * UHIS-3820 (WB1-B2): answers {@link PolicyViolationException} with HTTP 422. The body has the usual error fields
 * ({@code dateTime}, {@code status}, {@code errorCode}, {@code message}, {@code exception}) plus {@code code}
 * ({@code policy_violation} or {@code publish_blocked}) and {@code errors}: one entry per problem, each with its
 * {@code path}, {@code formType}, {@code fieldId} and {@code message}. Ordered first, so the common handler does not
 * turn it into a 500.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PolicyViolationHandler {

    /** The reason text clients have always received with this 422 (Spring 7 renamed the status to "Unprocessable Content"). */
    static final String REASON = "Unprocessable Entity";

    @ExceptionHandler(PolicyViolationException.class)
    public ResponseEntity<Map<String, Object>> handle(PolicyViolationException exception) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dateTime", System.currentTimeMillis());
        body.put("status", false);
        body.put("errorCode", HttpStatus.UNPROCESSABLE_CONTENT.value());
        body.put("message", exception.getMessage());
        body.put("exception", REASON);
        body.put("code", exception.getCode());
        body.put("errors", exception.getProblems());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(body);
    }
}

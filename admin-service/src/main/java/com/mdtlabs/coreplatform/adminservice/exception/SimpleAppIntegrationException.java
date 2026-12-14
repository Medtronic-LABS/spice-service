package com.mdtlabs.coreplatform.adminservice.exception;

import java.util.List;

import org.springframework.http.HttpStatus;

/**
 * <p>
 * A request to a SimpleApp integration API (the district gate API) is refused; carries the HTTP status and the
 * machine-readable error of the answer. Messages never contain request values.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 20, 2026
 */
public class SimpleAppIntegrationException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<String> details;

    public SimpleAppIntegrationException(HttpStatus status, String code, String message, List<String> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = List.copyOf(details);
    }

    public SimpleAppIntegrationException(HttpStatus status, String code, String message) {
        this(status, code, message, List.of());
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public List<String> getDetails() {
        return details;
    }
}

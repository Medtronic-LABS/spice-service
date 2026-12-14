package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>
 * The body of every refused SimpleApp integration request: {@code {"success": false, "error": {"code", "message", "details"}}}.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 20, 2026
 */
public record SimpleAppIntegrationErrorResponse(
        @JsonProperty("success") boolean success,
        @JsonProperty("error") Error error) {

    /**
     * @param code    stable machine-readable code
     * @param details one entry per problem (may be empty)
     */
    public record Error(
            @JsonProperty("code") String code,
            @JsonProperty("message") String message,
            @JsonProperty("details") List<String> details) {
    }

    public static SimpleAppIntegrationErrorResponse of(String code, String message, List<String> details) {
        return new SimpleAppIntegrationErrorResponse(false, new Error(code, message, details));
    }
}

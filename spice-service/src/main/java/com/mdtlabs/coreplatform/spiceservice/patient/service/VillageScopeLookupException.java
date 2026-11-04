package com.mdtlabs.coreplatform.spiceservice.patient.service;

/**
 * Thrown when an admin-service dependency call needed to resolve the community village scope fails
 * (HTTP error, timeout, connection failure, ...). It is distinct from an unresolved scope, which is a
 * successful lookup that found no usable facility or chiefdom: a failure means the scope is unknown,
 * so callers must never treat it as "no villages" or "no patients". The original exception is kept as
 * the cause.
 */
public class VillageScopeLookupException extends RuntimeException {

    private static final long serialVersionUID = 4120733558021346091L;

    public VillageScopeLookupException(String message, Throwable cause) {
        super(message, cause);
    }
}

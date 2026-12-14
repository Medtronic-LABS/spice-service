package com.mdtlabs.coreplatform.adminservice.exception;

/**
 * <p>
 * The identity-map rules refused a SPICE patient mapping (it is stored INVALID / CONFLICT, not returned as the HTTP status).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public class SpiceLinkConflictException extends RuntimeException {

    public SpiceLinkConflictException(String message) {
        super(message);
    }
}

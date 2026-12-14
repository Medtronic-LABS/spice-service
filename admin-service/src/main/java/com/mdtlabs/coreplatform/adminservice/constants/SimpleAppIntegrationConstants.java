package com.mdtlabs.coreplatform.adminservice.constants;

/**
 * <p>
 * Error codes shared by the SimpleApp integration APIs of admin-service (today the district gate API), so every refusal
 * has one shape ({@code SimpleAppIntegrationErrorResponse}).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 20, 2026
 */
public final class SimpleAppIntegrationConstants {

    public static final String ERR_INVALID_REQUEST = "INVALID_REQUEST";
    public static final String ERR_INVALID_JSON = "INVALID_JSON";
    public static final String ERR_NOT_AN_OBJECT = "NOT_A_JSON_OBJECT";
    public static final String ERR_BODY_TOO_LARGE = "REQUEST_TOO_LARGE";
    public static final String ERR_UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";
    public static final String ERR_NOT_FOUND = "NOT_FOUND";
    public static final String ERR_FORBIDDEN = "FORBIDDEN";
    public static final String ERR_INTERNAL = "INTERNAL_ERROR";
    public static final String MSG_INTERNAL = "The request could not be processed; no details are returned";

    private SimpleAppIntegrationConstants() {
    }
}

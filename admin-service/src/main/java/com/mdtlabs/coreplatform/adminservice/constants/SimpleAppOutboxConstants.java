package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * <p>
 * Literals of the SimpleApp outbox operator API (UHIS-3105): admin-service's paths and fields, the settings that reach
 * simple-app-service, and the paths, headers and fields of simple-app-service's internal outbox API that admin-service calls
 * (simple-integration-service {@code OutboxOperatorConstants}).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 07, 2026
 */
public final class SimpleAppOutboxConstants {

    // ---- admin-service paths (nginx exposes them under /admin-service) --------------------------------------------------
    public static final String BASE_PATH = "/simpleapp-integration";
    public static final String PATH_OUTBOX_ID = "outboxId";
    public static final String ROW_PATH = "/outbox/{" + PATH_OUTBOX_ID + "}";
    public static final String REPROCESS_PATH = ROW_PATH + "/reprocess";
    public static final String CONFIRM_DELIVERED_PATH = ROW_PATH + "/confirm-delivered";
    /** One page of a bulk reprocess (e.g. the rows a SimpleApp outage parked). */
    public static final String BULK_REPROCESS_PATH = "/outbox/bulk-reprocess";

    // ---- request ----------------------------------------------------------------------------------------------------------
    public static final String FIELD_REASON = "reason";
    /** Required (true) to resend an UNCONFIRMED row: SimpleApp may already have applied the earlier request. */
    public static final String FIELD_ACKNOWLEDGE_DUPLICATE_RISK = "acknowledge_duplicate_risk";
    /** The version verified in SimpleApp. */
    public static final String FIELD_DELIVERED_VERSION = "delivered_version";
    public static final Set<String> REPROCESS_FIELDS = Set.of(FIELD_REASON, FIELD_ACKNOWLEDGE_DUPLICATE_RISK);
    public static final Set<String> CONFIRM_DELIVERED_FIELDS = Set.of(FIELD_REASON, FIELD_DELIVERED_VERSION);
    /** Bulk reprocess: which parked rows (status, last-error prefix, parked window, page), how many, and why. */
    public static final String FIELD_STATUS = "status";
    public static final String FIELD_ERROR_PREFIX = "error_prefix";
    public static final String FIELD_PARKED_FROM = "parked_from";
    public static final String FIELD_PARKED_TO = "parked_to";
    public static final String FIELD_AFTER_OUTBOX_ID = "after_outbox_id";
    public static final String FIELD_LIMIT = "limit";
    public static final Set<String> BULK_REPROCESS_FIELDS = Set.of(FIELD_STATUS, FIELD_ERROR_PREFIX, FIELD_PARKED_FROM, FIELD_PARKED_TO,
            FIELD_AFTER_OUTBOX_ID, FIELD_LIMIT, FIELD_REASON, FIELD_ACKNOWLEDGE_DUPLICATE_RISK);
    /** The parked statuses simple-app-service reprocesses. */
    public static final Set<String> BULK_STATUSES = Set.of("FAILED", "BLOCKED", "UNCONFIRMED", "EXCLUDED");
    /** simple-app-service's page limit (its OutboxOperatorConstants.BULK_MAX_LIMIT): a page finishes inside the read timeout. */
    public static final int BULK_MAX_LIMIT = 100;
    public static final int BULK_MAX_ERROR_PREFIX_LENGTH = 200;
    /** The bodies are a reason and a flag or a version: anything larger is refused before it is read. */
    public static final int MAX_REQUEST_BYTES = 16_384;

    // ---- settings (application.yml) -------------------------------------------------------------------------------------
    /** simple-app-service's base URL; blank: the outbox API answers 503 (admin-service still starts). */
    public static final String PROP_SERVICE_URL = "${app.simple-app-service:}";
    /**
     * simple-app-service's operator key pair (its SIMPLEAPP_OPERATOR_ACCESS_KEY_ID / SIMPLEAPP_OPERATOR_SECRET_ACCESS_KEY): it
     * opens only the outbox operator API there, never the import API.
     */
    public static final String PROP_ACCESS_KEY_ID = "${app.simple-app-operator-access-key-id:}";
    public static final String PROP_SECRET_ACCESS_KEY = "${app.simple-app-operator-secret-access-key:}";
    public static final String PROP_CONNECT_TIMEOUT_MS = "${app.connectionTimeOut:5000}";
    public static final String PROP_READ_TIMEOUT_MS = "${app.readTimeOut:60000}";

    // ---- simple-app-service's internal outbox API ------------------------------------------------------------------------
    public static final String UPSTREAM_ROW_PATH = "/integration/outbox/{" + PATH_OUTBOX_ID + "}";
    public static final String UPSTREAM_REPROCESS_PATH = UPSTREAM_ROW_PATH + "/reprocess";
    public static final String UPSTREAM_CONFIRM_DELIVERED_PATH = UPSTREAM_ROW_PATH + "/confirm-delivered";
    public static final String UPSTREAM_BULK_REPROCESS_PATH = "/integration/outbox/bulk-reprocess";
    public static final String HEADER_ACCESS_KEY_ID = "accessKeyId";
    public static final String HEADER_SECRET_ACCESS_KEY = "secretAccessKey";
    /*
     * No actor field: simple-app-service records the SUPER_ADMIN named by auth-service's X-Internal-Assertion, which the client
     * forwards (common-service Constants.HEADER_INTERNAL_ASSERTION), and verifies it with auth-service's public key.
     */
    /** A refusal of simple-app-service: its reason name, message and (when a prerequisite still blocks the row) blocker. */
    public static final String UPSTREAM_FIELD_ERROR = "error";
    public static final String UPSTREAM_FIELD_MESSAGE = "message";
    public static final String UPSTREAM_FIELD_BLOCKER = "blocker";
    /**
     * A refusal's {@code error} is a reason name of simple-app-service ({@code OutboxReprocessingException.Reason}), e.g.
     * {@code NOT_PARKED}; Spring's default error body has the reason phrase there instead ({@code "Not Found"}), which is not one.
     */
    public static final Pattern UPSTREAM_REASON = Pattern.compile("^[A-Z][A-Z0-9]*+(?:_[A-Z0-9]++)*+$");
    /** The only reason simple-app-service answers with 404: the outbox row does not exist. */
    public static final String UPSTREAM_REASON_NOT_FOUND = "NOT_FOUND";

    // ---- errors -------------------------------------------------------------------------------------------------------------
    public static final String ERR_NOT_CONFIGURED = "SIMPLE_APP_SERVICE_NOT_CONFIGURED";
    public static final String ERR_UNAVAILABLE = "SIMPLE_APP_SERVICE_UNAVAILABLE";
    public static final String ERR_OUTBOX_API_UNAVAILABLE = "OUTBOX_API_UNAVAILABLE";
    public static final String ERR_REFUSED_CREDENTIALS = "SIMPLE_APP_SERVICE_REFUSED_CREDENTIALS";
    public static final String ERR_NO_INTERNAL_ASSERTION = "INTERNAL_ASSERTION_MISSING";
    public static final String ERR_UPSTREAM_FAILED = "SIMPLE_APP_SERVICE_FAILED";

    public static final String MSG_NOT_CONFIGURED = "simple-app-service is not configured for admin-service: set SIMPLE_APP_SERVICE,"
            + " SIMPLEAPP_OPERATOR_ACCESS_KEY_ID and SIMPLEAPP_OPERATOR_SECRET_ACCESS_KEY";
    public static final String MSG_NO_INTERNAL_ASSERTION = "This request has no internal assertion to identify the operator to"
            + " simple-app-service: auth-service must mint X-Internal-Assertion (INTERNAL_ASSERTION_PRIVATE_KEY on auth-service)";
    public static final String MSG_UNREACHABLE = "simple-app-service could not be reached or did not answer in time";
    public static final String MSG_OUTCOME_UNKNOWN = "; if this was a reprocess or confirm-delivered, GET the row before repeating it";
    public static final String MSG_OUTBOX_API_UNAVAILABLE = "simple-app-service does not offer the outbox API: its outbox worker is not"
            + " enabled (SIMPLEAPP_OUTBOX_WORKER_ENABLED)";
    public static final String MSG_REFUSED_CREDENTIALS = "simple-app-service refused admin-service's operator key pair: check"
            + " SIMPLEAPP_OPERATOR_ACCESS_KEY_ID / SIMPLEAPP_OPERATOR_SECRET_ACCESS_KEY of both services";
    public static final String MSG_UPSTREAM_FAILED = "simple-app-service could not complete the request (HTTP %d)";
    public static final String MSG_INVALID_OUTBOX_ID = "The outbox id must be a positive number";
    public static final String MSG_BULK_STATUS = "Field '" + FIELD_STATUS + "' is required: one of FAILED, BLOCKED, UNCONFIRMED, EXCLUDED";
    public static final String MSG_BULK_LIMIT = "Field '" + FIELD_LIMIT + "' must be 1-" + BULK_MAX_LIMIT;
    public static final String MSG_BULK_AFTER = "Field '" + FIELD_AFTER_OUTBOX_ID + "' must be a positive outbox id (the previous last_outbox_id)";
    public static final String MSG_BULK_ERROR_PREFIX = "Field '" + FIELD_ERROR_PREFIX + "' must be text of at most "
            + BULK_MAX_ERROR_PREFIX_LENGTH + " characters";
    public static final String MSG_BULK_PARKED_TIME = "Fields '" + FIELD_PARKED_FROM + "' and '" + FIELD_PARKED_TO
            + "' must be ISO-8601 instants (e.g. 2026-12-08T10:00:00Z), from before to";
    public static final String MSG_DELIVERED_VERSION_REQUIRED = "Field '" + FIELD_DELIVERED_VERSION
            + "' is required: the positive version number verified in SimpleApp";

    private SimpleAppOutboxConstants() {
    }
}

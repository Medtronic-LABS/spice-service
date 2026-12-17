package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.Map;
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
    /** Read only: the SimpleApp sync status of one record, named in the body by {@link #FIELD_RESOURCE_TYPE} and {@link #FIELD_RESOURCE_ID}. */
    public static final String SYNC_STATUS_PATH = "/outbox/sync-status";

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
    /**
     * Sync status search, every field optional: the FHIR resource type (e.g. Patient), the logical id (e.g. 123), the district
     * ({@link #FIELD_PARTITION_ID}, the district code = FHIR partition id), the patient the record belongs to
     * ({@link #FIELD_PARENT_PATIENT_ID}), what it is about ({@link #FIELD_RESOURCE_CATEGORY}), the {@link #FIELD_STATUS} (a sync status or an outbox
     * status, {@link #OUTBOX_STATUSES_BY_STATUS_FILTER}), and the page ({@link #FIELD_AFTER_OUTBOX_ID}, {@link #FIELD_LIMIT}).
     */
    public static final String FIELD_RESOURCE_TYPE = "resource_type";
    public static final String FIELD_RESOURCE_ID = "resource_id";
    public static final String FIELD_PARTITION_ID = "partition_id";
    /** The FHIR id of the patient the record belongs to, without the type prefix; a Patient row holds its own id. */
    public static final String FIELD_PARENT_PATIENT_ID = "parent_patient_id";
    /** What the record is about, e.g. HYPERTENSION ({@link #CATEGORIES_BY_FILTER}). */
    public static final String FIELD_RESOURCE_CATEGORY = "resource_category";
    public static final Set<String> SYNC_STATUS_FIELDS = Set.of(FIELD_RESOURCE_TYPE, FIELD_RESOURCE_ID, FIELD_PARTITION_ID,
            FIELD_PARENT_PATIENT_ID, FIELD_RESOURCE_CATEGORY, FIELD_STATUS, FIELD_AFTER_OUTBOX_ID, FIELD_LIMIT);
    /** The categories simple-integration-service stores (its ResourceCategory). */
    public static final String CATEGORY_PATIENT = "PATIENT";
    public static final String CATEGORY_HYPERTENSION = "HYPERTENSION";
    public static final String CATEGORY_DIABETES = "DIABETES";
    /** One Condition that names both diagnoses. */
    public static final String CATEGORY_HYPERTENSION_AND_DIABETES = CATEGORY_HYPERTENSION + "," + CATEGORY_DIABETES;
    public static final String CATEGORY_BLOOD_PRESSURE = "BLOOD_PRESSURE";
    public static final String CATEGORY_BLOOD_GLUCOSE = "BLOOD_GLUCOSE";
    public static final String CATEGORY_APPOINTMENT = "APPOINTMENT";
    public static final String CATEGORY_PRESCRIPTION = "PRESCRIPTION";
    public static final String CATEGORY_OTHER = "OTHER";
    /**
     * {@link #FIELD_RESOURCE_CATEGORY} filter → the stored categories it selects: a diagnosis also selects the Conditions that
     * name both diagnoses.
     */
    public static final Map<String, Set<String>> CATEGORIES_BY_FILTER = Map.of(
            CATEGORY_PATIENT, Set.of(CATEGORY_PATIENT),
            CATEGORY_HYPERTENSION, Set.of(CATEGORY_HYPERTENSION, CATEGORY_HYPERTENSION_AND_DIABETES),
            CATEGORY_DIABETES, Set.of(CATEGORY_DIABETES, CATEGORY_HYPERTENSION_AND_DIABETES),
            CATEGORY_HYPERTENSION_AND_DIABETES, Set.of(CATEGORY_HYPERTENSION_AND_DIABETES),
            CATEGORY_BLOOD_PRESSURE, Set.of(CATEGORY_BLOOD_PRESSURE),
            CATEGORY_BLOOD_GLUCOSE, Set.of(CATEGORY_BLOOD_GLUCOSE),
            CATEGORY_APPOINTMENT, Set.of(CATEGORY_APPOINTMENT),
            CATEGORY_PRESCRIPTION, Set.of(CATEGORY_PRESCRIPTION),
            CATEGORY_OTHER, Set.of(CATEGORY_OTHER));
    /** Rows per sync status page when {@link #FIELD_LIMIT} is not given, and the most a page may ask for. */
    public static final int SYNC_STATUS_DEFAULT_LIMIT = 50;
    public static final int SYNC_STATUS_MAX_LIMIT = 100;
    /** A FHIR resource type name (simple-integration-service OutboxOperatorConstants.RESOURCE_TYPE_PATTERN). */
    public static final Pattern RESOURCE_TYPE = Pattern.compile("^[A-Z][A-Za-z]{0,63}$");
    /** A FHIR logical id, without the type prefix or version (simple-integration-service OutboxOperatorConstants.RESOURCE_ID_PATTERN). */
    public static final Pattern RESOURCE_ID = Pattern.compile("^[A-Za-z0-9\\-.]{1,64}$");
    // ---- sync status answer: the outbox row's columns, plus the summary -------------------------------------------------
    /** Whether any outbox row matched; how many this page holds; the rows; where the next page starts; whether there is one. */
    public static final String FIELD_FOUND = "found";
    public static final String FIELD_COUNT = "count";
    public static final String FIELD_RECORDS = "records";
    public static final String FIELD_LAST_OUTBOX_ID = "last_outbox_id";
    public static final String FIELD_MORE = "more";
    /** The summary of {@link #FIELD_OUTBOX_STATUS} ({@link #SYNC_STATUS_BY_OUTBOX_STATUS}). */
    public static final String FIELD_SYNC_STATUS = "sync_status";
    /** The row's {@code status} column, unchanged. */
    public static final String FIELD_OUTBOX_STATUS = "outbox_status";
    public static final String FIELD_OUTBOX_ID = "outbox_id";
    public static final String FIELD_RESOURCE_VERSION = "resource_version";
    public static final String FIELD_DISPATCHED_VERSION = "dispatched_version";
    public static final String FIELD_RETRY_COUNT = "retry_count";
    public static final String FIELD_NEXT_RETRY_AT = "next_retry_at";
    /** The PHI-free rejection or block reason the worker stored. */
    public static final String FIELD_LAST_ERROR = "last_error";
    public static final String FIELD_CREATED_AT = "created_at";
    /** The last status change: for a SENT, REJECTED or UNCONFIRMED row, when the last delivery attempt ended. */
    public static final String FIELD_UPDATED_AT = "updated_at";
    public static final String FIELD_MESSAGE = "message";
    /** The outbox statuses (simple-integration-service IntegrationOutboxStatus, the table's CHECK constraint). */
    public static final String OUTBOX_SUCCESS = "SUCCESS";
    public static final String OUTBOX_FAILED = "FAILED";
    public static final String OUTBOX_BLOCKED = "BLOCKED";
    public static final String OUTBOX_PENDING = "PENDING";
    public static final String OUTBOX_PROCESSING = "PROCESSING";
    public static final String OUTBOX_UNCONFIRMED = "UNCONFIRMED";
    public static final String OUTBOX_EXCLUDED = "EXCLUDED";
    public static final String SYNC_SENT = "SENT";
    public static final String SYNC_REJECTED = "REJECTED";
    public static final String SYNC_BLOCKED = OUTBOX_BLOCKED;
    public static final String SYNC_IN_PROGRESS = "IN_PROGRESS";
    public static final String SYNC_UNCONFIRMED = OUTBOX_UNCONFIRMED;
    public static final String SYNC_EXCLUDED = OUTBOX_EXCLUDED;
    /** A status the table's CHECK constraint does not allow today (simple-integration-service IntegrationOutboxStatus). */
    public static final String SYNC_UNKNOWN = "UNKNOWN";
    /** Outbox status (simple-integration-service IntegrationOutboxStatus) → sync status. */
    public static final Map<String, String> SYNC_STATUS_BY_OUTBOX_STATUS = Map.of(
            OUTBOX_SUCCESS, SYNC_SENT,
            OUTBOX_FAILED, SYNC_REJECTED,
            OUTBOX_BLOCKED, SYNC_BLOCKED,
            OUTBOX_PENDING, SYNC_IN_PROGRESS,
            OUTBOX_PROCESSING, SYNC_IN_PROGRESS,
            OUTBOX_UNCONFIRMED, SYNC_UNCONFIRMED,
            OUTBOX_EXCLUDED, SYNC_EXCLUDED);
    /**
     * {@link #FIELD_STATUS} filter → the outbox statuses it selects: a sync status ({@link #SYNC_STATUS_BY_OUTBOX_STATUS}'s values)
     * or an outbox status itself.
     */
    public static final Map<String, Set<String>> OUTBOX_STATUSES_BY_STATUS_FILTER = Map.ofEntries(
            Map.entry(SYNC_SENT, Set.of(OUTBOX_SUCCESS)),
            Map.entry(OUTBOX_SUCCESS, Set.of(OUTBOX_SUCCESS)),
            Map.entry(SYNC_REJECTED, Set.of(OUTBOX_FAILED)),
            Map.entry(OUTBOX_FAILED, Set.of(OUTBOX_FAILED)),
            Map.entry(OUTBOX_BLOCKED, Set.of(OUTBOX_BLOCKED)),
            Map.entry(SYNC_IN_PROGRESS, Set.of(OUTBOX_PENDING, OUTBOX_PROCESSING)),
            Map.entry(OUTBOX_PENDING, Set.of(OUTBOX_PENDING)),
            Map.entry(OUTBOX_PROCESSING, Set.of(OUTBOX_PROCESSING)),
            Map.entry(OUTBOX_UNCONFIRMED, Set.of(OUTBOX_UNCONFIRMED)),
            Map.entry(OUTBOX_EXCLUDED, Set.of(OUTBOX_EXCLUDED)));
    public static final String MSG_SYNC_STATUS_NOT_FOUND = "No outbox entry matches: the record was never captured for SimpleApp"
            + " (its type or code is not sent, it was not swept yet, or its district is not configured), it is stored in another"
            + " district, or it has another status (a search by patient or category only finds records processed since those are"
            + " stored)";

    /** The parked statuses simple-app-service reprocesses. */
    public static final Set<String> BULK_STATUSES = Set.of(OUTBOX_FAILED, OUTBOX_BLOCKED, OUTBOX_UNCONFIRMED, OUTBOX_EXCLUDED);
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
    /** How a validation message names the field it is about. */
    private static final String FIELD_PREFIX = "Field '";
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
    public static final String MSG_BULK_STATUS = FIELD_PREFIX + FIELD_STATUS + "' is required: one of FAILED, BLOCKED, UNCONFIRMED, EXCLUDED";
    public static final String MSG_BULK_LIMIT = FIELD_PREFIX + FIELD_LIMIT + "' must be 1-" + BULK_MAX_LIMIT;
    public static final String MSG_BULK_AFTER = FIELD_PREFIX + FIELD_AFTER_OUTBOX_ID + "' must be 0 (from the start) or the previous answer's"
            + " last_outbox_id, a whole number";
    public static final String MSG_BULK_ERROR_PREFIX = FIELD_PREFIX + FIELD_ERROR_PREFIX + "' must be text of at most "
            + BULK_MAX_ERROR_PREFIX_LENGTH + " characters";
    public static final String MSG_BULK_PARKED_TIME = "Fields '" + FIELD_PARKED_FROM + "' and '" + FIELD_PARKED_TO
            + "' must be ISO-8601 instants (e.g. 2026-12-08T10:00:00Z), from before to";
    public static final String MSG_SYNC_STATUS_RESOURCE_TYPE = FIELD_PREFIX + FIELD_RESOURCE_TYPE
            + "' must be a FHIR resource type, e.g. Patient, Observation, Condition, Appointment, MedicationRequest";
    public static final String MSG_SYNC_STATUS_RESOURCE_ID = FIELD_PREFIX + FIELD_RESOURCE_ID
            + "' must be the FHIR logical id (1-64 letters, digits, '-' or '.'), without the type prefix or version, e.g. 123";
    public static final String MSG_SYNC_STATUS_PARTITION = FIELD_PREFIX + FIELD_PARTITION_ID
            + "' must be the district's code (its FHIR partition id), a positive number";
    public static final String MSG_SYNC_STATUS_PARENT_PATIENT_ID = FIELD_PREFIX + FIELD_PARENT_PATIENT_ID
            + "' must be the patient's FHIR logical id (1-64 letters, digits, '-' or '.'), without 'Patient/', e.g. 123";
    public static final String MSG_SYNC_STATUS_RESOURCE_CATEGORY = FIELD_PREFIX + FIELD_RESOURCE_CATEGORY + "' must be one of PATIENT,"
            + " HYPERTENSION, DIABETES, BLOOD_PRESSURE, BLOOD_GLUCOSE, APPOINTMENT, PRESCRIPTION, OTHER";
    public static final String MSG_SYNC_STATUS_STATUS = FIELD_PREFIX + FIELD_STATUS + "' must be one of SENT, REJECTED, BLOCKED,"
            + " IN_PROGRESS, UNCONFIRMED, EXCLUDED, or an outbox status: SUCCESS, FAILED, PENDING, PROCESSING";
    public static final String MSG_SYNC_STATUS_LIMIT = FIELD_PREFIX + FIELD_LIMIT + "' must be 1-" + SYNC_STATUS_MAX_LIMIT
            + " (default " + SYNC_STATUS_DEFAULT_LIMIT + ")";
    public static final String MSG_DELIVERED_VERSION_REQUIRED = FIELD_PREFIX + FIELD_DELIVERED_VERSION
            + "' is required: the positive version number verified in SimpleApp";

    private SimpleAppOutboxConstants() {
    }
}

package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * <p>
 * Literals of the SPICE patient link API: paths, JSON fields of the upload (everything is in the request body), validation
 * limits, the tables of the user-service database the upload writes and its reports read (user-service's
 * {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql}), and the fhir-server Patient searches that match a SPICE
 * patient to a UHIS Patient. Facility uploads still call simple-app-service; patient linking does not.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 27, 2026
 */
public final class SimpleAppSpiceLinkConstants {

    // ---- paths (nginx exposes them under /admin-service) -------------------------------------------------------------
    public static final String BASE_PATH = "/simpleapp-integration/spice-patients";
    public static final String PATH_PARTITION_ID = "partitionId";
    /** A district's report: its SPICE patients as the patient identity map holds them. */
    public static final String REPORT_PATH = "/{" + PATH_PARTITION_ID + "}";
    public static final String PARAM_STATUS = "status";
    public static final String PARAM_ERROR_CODE = "error_code";
    public static final String PARAM_OFFSET = "offset";
    public static final String PARAM_LIMIT = "limit";
    public static final int DEFAULT_ROW_LIMIT = 100;
    public static final int MAX_ROW_LIMIT = 1000;

    // ---- upload body ---------------------------------------------------------------------------------------------------
    public static final String FIELD_PARTITION_ID = "partition_id";
    public static final String FIELD_DRY_RUN = "dry_run";
    public static final String FIELD_RECORDS = "records";
    /** A dry run ({@code dry_run: true}) is matched and reported, never stored. */
    public static final Set<String> UPLOAD_FIELDS = Set.of(FIELD_PARTITION_ID, FIELD_DRY_RUN, FIELD_RECORDS);

    // ---- one record (the five fields the migration team supplies) ------------------------------------------------------
    public static final String FIELD_PATIENT_ID = "patient_id";
    public static final String FIELD_SPICE_LEGACY_FHIR_ID = "spice_legacy_fhir_id";
    public static final String FIELD_FHIR_RESOURCE_TYPE = "fhir_resource_type";
    public static final String FIELD_SIMPLE_APP_STATUS = "simple_app_status";
    public static final String FIELD_NATIONAL_ID = "national_id";
    public static final Set<String> RECORD_FIELDS = Set.of(FIELD_PATIENT_ID, FIELD_SPICE_LEGACY_FHIR_ID, FIELD_FHIR_RESOURCE_TYPE,
            FIELD_SIMPLE_APP_STATUS, FIELD_NATIONAL_ID);
    /** SPICE's {@code simple_app_status} of a patient SimpleApp accepted. */
    public static final String SIMPLE_APP_STATUS_SUCCESS = "SUCCESS";
    /** SPICE's {@code simple_app_status} of a patient SimpleApp did not accept. */
    public static final String SIMPLE_APP_STATUS_FAILURE = "FAILURE";
    public static final Set<String> SIMPLE_APP_STATUSES = Set.of(SIMPLE_APP_STATUS_SUCCESS, SIMPLE_APP_STATUS_FAILURE);
    public static final Pattern DIGITS = Pattern.compile("\\d+");

    // ---- column widths --------------------------------------------------------------------------------------------------
    public static final int MAX_REASON_LENGTH = 4000;
    public static final int MAX_LEGACY_ID_LENGTH = 64;
    public static final int MAX_RESOURCE_TYPE_LENGTH = 40;
    public static final int MAX_NATIONAL_ID_LENGTH = 40;
    public static final int MAX_ACTOR_LENGTH = 200;
    public static final int MAX_ROW_REASON_LENGTH = 500;

    // ---- settings (application.yml) -------------------------------------------------------------------------------------
    public static final String PROP_MAX_RECORDS = "${app.simpleapp-spice-link.max-records:20000}";
    public static final String PROP_MAX_REQUEST_BYTES = "${app.simpleapp-spice-link.max-request-bytes:20000000}";
    /** Ids per identity-map query of an upload's batched lookups (one query per chunk instead of one per record). */
    public static final String PROP_LOOKUP_BATCH_SIZE = "${app.simpleapp-spice-link.lookup-batch-size:1000}";

    /**
     * The device ids (comma-separated) the data migration sent its offline-sync records with. Empty, the default, turns the
     * offline-sync fallback of the patient lookup off.
     */
    public static final String PROP_MIGRATION_DEVICE_IDS = "${app.simpleapp-spice-link.migration-device-ids:}";
    public static final String LIST_SEPARATOR = ",";

    // ---- tables and values ----------------------------------------------------------------------------------------------
    /** A SPICE upload has no tables: its result is in the identity maps (source SPICE_LINK). */
    public static final String PATIENT_MAP_TABLE = "simple_app_patient_identity_map";
    public static final String FACILITY_MAP_TABLE = "simple_app_facility_identity_map";
    public static final String INTEGRATION_DISTRICT_TABLE = "simple_app_district";
    public static final String DISTRICT_TABLE = "district";
    /** offline-service's records, only read: {@code reference_id} is the SPICE patient id on the migration's own ones. */
    public static final String OFFLINE_SYNC_TABLE = "offline_sync";
    public static final String OFFLINE_SYNC_ARCHIVE_TABLE = "offline_sync_archive";
    public static final String OFFLINE_SYNC_TYPE_MEMBER = "HouseholdMember";
    public static final String OFFLINE_SYNC_STATUS_SUCCESS = "Success";
    public static final String SOURCE_SPICE_LINK = "SPICE_LINK";
    public static final String OUTCOME_INVALID = "INVALID";
    /** Matched: stored CANDIDATE and validated at once. Counted, not listed in the upload answer. */
    public static final String OUTCOME_LINKED = "LINKED";
    /** SPICE tried to push the patient to SimpleApp and the push FAILED: UHIS does not send it either. */
    public static final String OUTCOME_SPICE_PUSH_FAILED = "SPICE_PUSH_FAILED";
    public static final String OUTCOME_NO_UHIS_PATIENT = "NO_UHIS_PATIENT";
    public static final String REASON_NO_UHIS_PATIENT = "no UHIS Patient in the district carries this patient_id as base-entity-id";
    /** Several UHIS Patients carry the patient_id, or the same SPICE id / UHIS Patient is on several records. */
    public static final String OUTCOME_MULTIPLE_MATCHES = "MULTIPLE_MATCHES";
    public static final String OUTCOME_CONFLICT = "CONFLICT";
    /** An active mapping already uses this SimpleApp id: it is left as it is, and a stale open row is closed. */
    public static final String OUTCOME_ALREADY_LINKED = "ALREADY_LINKED";
    public static final String OUTCOME_NOT_A_PATIENT_ROW = "NOT_A_PATIENT_ROW";
    public static final String WARNING_NATIONAL_ID_DIFFERS = "NATIONAL_ID_DIFFERS";
    /**
     * The patient_id matched one UHIS Patient but both sides carry a national id and none agree: the identity is uncertain, so
     * the record is stored INVALID (error_code = this) and is not linked until it is corrected.
     */
    public static final String OUTCOME_NATIONAL_ID_DIFFERS = WARNING_NATIONAL_ID_DIFFERS;
    public static final String MAPPING_CANDIDATE = "CANDIDATE";
    public static final String MAPPING_VALIDATED = "VALIDATED";
    public static final String MAPPING_CORRECTED = "CORRECTED";
    public static final String MAPPING_SUPERSEDED = "SUPERSEDED";
    /** Outcomes stored as an INVALID map row (error_code = the outcome). A match is stored as a CANDIDATE, then validated. */
    public static final Set<String> STORED_INVALID_OUTCOMES = Set.of(OUTCOME_NO_UHIS_PATIENT, OUTCOME_MULTIPLE_MATCHES,
            OUTCOME_CONFLICT, OUTCOME_SPICE_PUSH_FAILED, OUTCOME_NATIONAL_ID_DIFFERS);
    /** The error_message column is clipped here, as the previous upload did. */
    public static final int MAX_STORED_REASON_LENGTH = 500;
    public static final String PATIENT_REFERENCE_PREFIX = "Patient/";
    public static final String BLOCKER_MARKER_OPEN = "(";
    public static final String MARKER_SUFFIX = ")";
    /** Every {@code (...)} token of an outbox row's last_error: the blockers the worker recorded, one of them a marker above. */
    public static final String BLOCKER_TOKEN_PATTERN = "\\([^()]+\\)";
    /** Statuses a district's report can be filtered on (the identity map's). */
    public static final Set<String> MAPPING_STATUSES = Set.of(MAPPING_CANDIDATE, MAPPING_VALIDATED, MAPPING_CORRECTED, OUTCOME_INVALID,
            MAPPING_SUPERSEDED);
    public static final Pattern ERROR_CODE = Pattern.compile("^[A-Z0-9_]{1,50}$");

    // ---- fhir-mapper lookups (the match reads FHIR through fhir-mapper, never fhir-server directly) --------------------
    public static final String FHIR_MAPPER_SPICE_PATIENTS_PATH = "/spice-link/patients-by-base-entity-id";
    public static final String FHIR_MAPPER_SPICE_ORGANIZATIONS_PATH = "/spice-link/live-organizations";
    public static final String FHIR_MAPPER_SPICE_MEMBERS_PATH = "/spice-link/members-by-id";
    public static final String FHIR_PATIENT = "Patient";
    /** Ids per fhir-mapper patient or member lookup call; fhir-mapper accepts at most 1000 and searches them in small chunks itself. */
    public static final int SPICE_LOOKUP_REQUEST_SIZE = 500;
    /**
     * Ids per fhir-mapper live-Organization lookup call. Smaller than the patient one: fhir-mapper searches an Organization
     * call's 25-id chunks one after another (patient chunks run in parallel), so 500 ids were 20 sequential searches that could
     * pass the read timeout; 100 are 4.
     */
    public static final String PROP_ORGANIZATION_LOOKUP_REQUEST_SIZE = "${app.simpleapp-spice-link.organization-lookup-request-size:100}";
    /** The most ids fhir-mapper accepts in one lookup call. */
    public static final int SPICE_LOOKUP_MAX_REQUEST_SIZE = 1000;
    public static final String MSG_ORGANIZATION_LOOKUP_REQUEST_SIZE = "app.simpleapp-spice-link.organization-lookup-request-size must be"
            + " 1-" + SPICE_LOOKUP_MAX_REQUEST_SIZE + ", was ";
    /** Characters removed before two national ids are compared (the migration removed them too). */
    public static final String NATIONAL_ID_SEPARATORS = "[\\s,\\-./]";

    public static final String FIELD_ACTOR = "actor";
    public static final String FIELD_LINE_NUMBER = "line_number";
    public static final String FIELD_OUTCOME = "outcome";
    public static final String FIELD_LOOKUP = "lookup";
    public static final String FIELD_LOOKUP_COUNTS = "lookup_counts";

    // ---- error codes of this API (the shared ones are SimpleAppIntegrationConstants') ----------------------------------
    public static final String ERR_NOT_AN_ARRAY = "NOT_A_JSON_ARRAY";
    public static final String ERR_TOO_MANY_RECORDS = "TOO_MANY_RECORDS";
    /** fhir-mapper could not be reached, timed out, or refused a SPICE lookup. */
    public static final String ERR_FHIR_SERVICE = "FHIR_SERVICE_ERROR";

    /** {@code (Patient/900)}: the outbox marker a mapping change of that patient releases. */
    public static String blockerMarker(String patientReference) {
        return BLOCKER_MARKER_OPEN + patientReference + MARKER_SUFFIX;
    }

    private SimpleAppSpiceLinkConstants() {
    }
}

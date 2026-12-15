package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * Literals of the SPICE facility link API and of the export of UHIS facilities without a SimpleApp facility mapping: paths,
 * JSON fields (the four fields the migration team supplies; everything is in the request body), the tables of the
 * user-service database it reads and writes (user-service {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql};
 * simple-app-service does the matching), and the CSV columns. Upload limits and the shared upload fields are those of the patient
 * link ({@link SimpleAppSpiceLinkConstants}).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
public final class SimpleAppSpiceFacilityConstants {

    // ---- paths (nginx exposes them under /admin-service) -------------------------------------------------------------
    public static final String BASE_PATH = "/simpleapp-integration";
    public static final String UPLOAD_PATH = "/spice-facilities";
    /** A district's report: its SPICE sites as the facility identity map holds them. */
    public static final String REPORT_PATH = UPLOAD_PATH + "/{" + SimpleAppSpiceLinkConstants.PATH_PARTITION_ID + "}";
    public static final String EXPORT_PATH = "/facilities/unmapped";
    public static final String PARAM_PARTITION_ID = "partition_id";

    // ---- one record (the four fields the migration team supplies) ------------------------------------------------------
    public static final String FIELD_SPICE_SITE_ID = "spice_site_id";
    public static final String FIELD_SPICE_SITE_NAME = "spice_site_name";
    public static final String FIELD_SPICE_ORGANIZATION_ID = "spice_organization_id";
    public static final String FIELD_SIMPLE_APP_STATUS = "simple_app_status";
    public static final Set<String> RECORD_FIELDS = Set.of(FIELD_SPICE_SITE_ID, FIELD_SPICE_SITE_NAME, FIELD_SPICE_ORGANIZATION_ID,
            FIELD_SIMPLE_APP_STATUS);
    public static final int MAX_SITE_NAME_LENGTH = 255;
    public static final int MAX_ORGANIZATION_ID_LENGTH = 100;
    public static final int MAX_STATUS_LENGTH = 20;

    // ---- tables -----------------------------------------------------------------------------------------------------------
    public static final String FACILITY_MAP_TABLE = "simple_app_facility_identity_map";
    public static final String HEALTH_FACILITY_TABLE = "health_facility";
    public static final String DISTRICT_TABLE = "district";
    public static final String CHIEFDOM_TABLE = "chiefdom";
    public static final String ORGANIZATION_RESOURCE_TYPE = "Organization";
    public static final String ORGANIZATION_REFERENCE_PREFIX = "Organization/";
    /** Mapping statuses that make a facility mapping active (it is used to synchronise). */
    public static final String ACTIVE_MAPPING_STATUSES = "'VALIDATED', 'CORRECTED'";

    // ---- outcomes of one SPICE site (the INVALID ones are the error_code of its INVALID map row) ----------------------
    public static final String OUTCOME_INVALID = SimpleAppSpiceLinkConstants.OUTCOME_INVALID;
    public static final String OUTCOME_LINKED = "LINKED";
    public static final String OUTCOME_ALREADY_LINKED = "ALREADY_LINKED";
    public static final String OUTCOME_NO_MATCH = "NO_MATCH";
    public static final String OUTCOME_MULTIPLE_MATCHES = "MULTIPLE_MATCHES";
    /** The matched UHIS facility has no FHIR Organization id, or that Organization is not a live resource. */
    public static final String OUTCOME_NO_UHIS_ORGANIZATION = "NO_UHIS_ORGANIZATION";
    public static final String OUTCOME_CONFLICT = "CONFLICT";
    /** The migration team reported SPICE's site status as FAILURE: kept as information, never a reason to refuse. */
    public static final String WARNING_SPICE_SITE_STATUS_FAILURE = "SPICE_SITE_STATUS_FAILURE";
    public static final String SIMPLE_APP_STATUS_FAILURE = "FAILURE";
    /** Characters the migration turns into spaces before comparing facility names. */
    public static final String NAME_SEPARATORS = "[()\\-_/.,]+";
    /** Word the migration drops from facility names before comparing them. */
    public static final String IGNORED_NAME_WORD = "upazila";
    public static final int MAX_STORED_REASON_LENGTH = 500;
    public static final java.util.Set<String> STORED_INVALID_OUTCOMES = java.util.Set.of(OUTCOME_NO_MATCH, OUTCOME_MULTIPLE_MATCHES,
            OUTCOME_NO_UHIS_ORGANIZATION, OUTCOME_CONFLICT);

    /** The exact text a facility change searches for in an outbox {@code last_error}: {@code (Organization/12)}. */
    public static String blockerMarker(String organizationReference) {
        return SimpleAppSpiceLinkConstants.BLOCKER_MARKER_OPEN + organizationReference + SimpleAppSpiceLinkConstants.MARKER_SUFFIX;
    }

    // ---- CSV export -------------------------------------------------------------------------------------------------------
    public static final String CSV_MEDIA_TYPE = "text/csv";
    public static final String CSV_FILE_NAME = "uhis-facilities-without-simpleapp-mapping.csv";
    /**
     * Columns of the export. No SimpleApp facility CSV template is available in this project, so only UHIS facility data is
     * exported; SimpleApp's template columns must be confirmed with SimpleApp before upload.
     */
    public static final String CSV_COLUMN_DISTRICT = "district";
    public static final String CSV_COLUMN_UPAZILA = "upazila";
    public static final List<String> CSV_COLUMNS = List.of("uhis_organization_id", "uhis_health_facility_id", "facility_name",
            "facility_type", "facility_code", CSV_COLUMN_DISTRICT, "district_code", CSV_COLUMN_UPAZILA, "address", "city",
            "postal_code", "latitude", "longitude");
    /** First characters a spreadsheet would treat as a formula; such a cell is prefixed with an apostrophe. */
    public static final Set<Character> CSV_FORMULA_PREFIXES = Set.of('=', '+', '-', '@', '\t', '\r');

    private SimpleAppSpiceFacilityConstants() {
    }
}

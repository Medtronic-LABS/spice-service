package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * <p>
 * Literals of the manual SimpleApp facility registration: the API paths and fields, the columns user-service
 * {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql} has on the facility identity map, the statuses, and
 * the texts the API answers with. fhir-server's facility registration job validates a registered row
 * ({@code FacilityIdentityConstants} holds the same status values there).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
public final class SimpleAppFacilityRegistrationConstants {

    // ---- paths (nginx exposes them under /admin-service) -------------------------------------------------------------
    public static final String BASE_PATH = "/simpleapp-integration";
    public static final String PATH_FHIR_ID = "fhirId";
    public static final String REGISTRATION_PATH = "/facilities/{" + PATH_FHIR_ID + "}/simpleapp-registration";

    // ---- request ----------------------------------------------------------------------------------------------------------
    public static final String FIELD_SIMPLEAPP_FACILITY_ID = "simpleapp_facility_id";
    public static final String FIELD_REASON = "reason";
    public static final Set<String> REGISTER_FIELDS = Set.of(FIELD_SIMPLEAPP_FACILITY_ID, FIELD_REASON);
    public static final int MAX_SIMPLEAPP_FACILITY_ID_LENGTH = 100;
    /** A FHIR logical id: 1-64 of {@code A-Z a-z 0-9 - .}. */
    public static final Pattern FHIR_ID = Pattern.compile("^[A-Za-z0-9\\-.]{1,64}$");
    /** Visible characters only (the id travels in an HTTP header to simple-app-service). */
    public static final Pattern SIMPLEAPP_FACILITY_ID = Pattern.compile("^[^\\s\\p{Cntrl}]+$");

    // ---- tables and values ----------------------------------------------------------------------------------------------
    public static final String MAP_TABLE = "simple_app_facility_identity_map";
    public static final String HEALTH_FACILITY_TABLE = "health_facility";
    public static final String DISTRICT_TABLE = "district";
    public static final String ORGANIZATION_REFERENCE_PREFIX = "Organization/";
    public static final String MAPPING_CANDIDATE = "CANDIDATE";
    public static final String MAPPING_INVALID = "INVALID";
    public static final String MAPPING_SUPERSEDED = "SUPERSEDED";
    public static final Set<String> ACTIVE_MAPPINGS = Set.of("VALIDATED", "CORRECTED");
    public static final String ACTIVE_MAPPING_STATUSES = "'VALIDATED', 'CORRECTED'";

    /**
     * Not registered in SimpleApp yet: the pending row added when a health facility is created (CANDIDATE, no SimpleApp id;
     * never used to synchronise). Same values as SPICE's {@code simple_app_status}.
     */
    public static final String STATUS_FAILURE = "FAILURE";
    /** Registered in SimpleApp: an operator gave the SimpleApp facility id; fhir-server's job validates the row. */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /**
     * Whether a health facility creation adds its pending row (off by default: environments without the SimpleApp
     * integration, or without user-service's SimpleApp tables yet, write nothing); environment variable {@link #ENV_RECORD_ON_CREATE}.
     */
    public static final String PROP_RECORD_ON_CREATE = "${app.simpleapp-facility-registration.record-on-create:false}";
    public static final String ENV_RECORD_ON_CREATE = "SIMPLEAPP_FACILITY_REGISTRATION_RECORD_ON_CREATE";
    /** PostgreSQL SQLSTATE undefined_table: user-service's SimpleApp Flyway script has not run in this database yet. */
    public static final String SQL_STATE_UNDEFINED_TABLE = "42P01";

    /** Actor of a pending row when no authenticated user is known. */
    public static final String ACTOR_FACILITY_CREATION = "system:health-facility-create";
    public static final String REASON_FAILURE = "Health facility created in UHIS; not registered in SimpleApp yet";

    // ---- errors -------------------------------------------------------------------------------------------------------------
    public static final String ERR_ALREADY_MAPPED = "FACILITY_ALREADY_MAPPED";
    public static final String ERR_SIMPLEAPP_FACILITY_TAKEN = "SIMPLEAPP_FACILITY_TAKEN";
    public static final String ERR_REGISTRATION_CONFLICT = "REGISTRATION_CONFLICT";

    // ---- what to do next (answer of both endpoints) ---------------------------------------------------------------------
    public static final String NEXT_REGISTER = "Create the facility in SimpleApp's dashboard, then PUT its SimpleApp facility id to"
            + " this API. Until then its patients stay BLOCKED (MAPPING_MISSING).";
    public static final String NEXT_WAIT = "Registered: fhir-server validates it within about a minute, then the patients waiting on"
            + " this facility are sent.";
    public static final String NEXT_APPROVE_SPICE_LINK = "A SPICE facility upload proposed simpleapp_facility_id for this facility but"
            + " it is not mapped yet: run a live SPICE facility upload of its district again (it validates the match), or PUT the id"
            + " to this API.";
    public static final String NEXT_REFUSED = "The registration was refused (see error_message). Check the SimpleApp facility id and"
            + " register again.";
    public static final String NEXT_DONE = "Mapped: the facility's patients and readings are sent to SimpleApp under"
            + " simpleapp_facility_id.";

    private SimpleAppFacilityRegistrationConstants() {
    }
}

package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.Set;

/**
 * <p>
 * Literals of the district backfill API: paths, the JSON fields of a request (district, batch size, batch limit, reason), the
 * setting that names the resource types every backfill queues, limits, and the tables it reads and writes in the user-service
 * database. fhir-server's backfill job claims the REQUESTED runs (user-service Flyway {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql}).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
public final class SimpleAppBackfillConstants {

    // ---- paths (nginx exposes them under /admin-service) -------------------------------------------------------------
    public static final String BASE_PATH = "/simpleapp-integration/backfills";
    public static final String PATH_RUN_ID = "runId";
    public static final String RUN_PATH = "/{" + PATH_RUN_ID + "}";
    public static final String PARAM_PARTITION_ID = "partition_id";
    public static final String PARAM_LIMIT = "limit";
    public static final int DEFAULT_LIST_LIMIT = 20;
    public static final int MAX_LIST_LIMIT = 200;

    // ---- request body -----------------------------------------------------------------------------------------------
    public static final String FIELD_PARTITION_ID = "partition_id";
    public static final String FIELD_BATCH_SIZE = "batch_size";
    public static final String FIELD_MAX_BATCHES = "max_batches";
    public static final String FIELD_REASON = "reason";
    public static final Set<String> REQUEST_FIELDS = Set.of(FIELD_PARTITION_ID, FIELD_BATCH_SIZE, FIELD_MAX_BATCHES, FIELD_REASON);

    // ---- settings (application.yml) -------------------------------------------------------------------------------------
    /** The resource types every requested backfill queues ({@code SIMPLEAPP_BACKFILL_RESOURCE_TYPES}, comma-separated). */
    public static final String PROP_RESOURCE_TYPES = "${app.simpleapp-backfill.resource-types}";

    /** The resource types the configuration may name: those the SimpleApp outbox synchronises (fhir-server checks them too). */
    public static final Set<String> RESOURCE_TYPES = Set.of("Patient", "Observation", "Condition", "Appointment", "MedicationRequest");
    /** Types fhir-server backfills without a migration cutoff (identity records); every other type needs the district's cutoff. */
    public static final Set<String> TYPES_WITHOUT_CUTOFF = Set.of("Patient");

    public static final int DEFAULT_BATCH_SIZE = 500;
    public static final int MIN_BATCH_SIZE = 1;
    public static final int MAX_BATCH_SIZE = 10_000;
    /** 0 = until the scope is done. */
    public static final int DEFAULT_MAX_BATCHES = 0;
    public static final int MAX_REASON_LENGTH = 4000;
    public static final int MAX_ACTOR_LENGTH = 200;
    public static final String LIST_SEPARATOR = ",";

    // ---- tables and values (shared with fhir-server) ----------------------------------------------------------------
    public static final String RUN_TABLE = "simple_app_integration_backfill_run";
    public static final String DISTRICT_TABLE = "district";
    public static final String DISTRICT_STATE_TABLE = "simple_app_district";
    public static final String STATUS_REQUESTED = "REQUESTED";
    public static final String STATUS_RUNNING = "RUNNING";
    /** The partial unique index that allows one REQUESTED/RUNNING run per district (user-service Flyway V2026_12_08_000). */
    public static final String ONE_ACTIVE_RUN_INDEX = "simple_app_integration_backfill_run_one_active_uq";

    // ---- error codes of this API (the shared ones are SimpleAppIntegrationConstants') ----------------------------------
    public static final String ERR_BACKFILL_IN_PROGRESS = "BACKFILL_IN_PROGRESS";
    public static final String ERR_CUTOFF_MISSING = "CUTOFF_MISSING";

    private SimpleAppBackfillConstants() {
    }
}

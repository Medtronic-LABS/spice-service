package com.mdtlabs.coreplatform.adminservice.constants;

import java.util.Set;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * <p>
 * Literals of the SimpleApp district gate API (gate mode and migration cutoff of a district): paths, JSON fields, gate modes, the integration tables of the user-service
 * database it writes (created by user-service's {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql}) and the
 * outbox values it shares with fhir-server's worker. The shared error codes are in
 * {@link SimpleAppIntegrationConstants}.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SimpleAppDistrictGateConstants {

    // ---- paths (nginx exposes them under /admin-service) -------------------------------------------------------------

    public static final String BASE_PATH = "/simpleapp-integration/district-gates";
    public static final String PATH_PARTITION_ID = "partitionId";
    public static final String GATE_PATH = "/{" + PATH_PARTITION_ID + "}";

    // ---- request / response fields --------------------------------------------------------------------------------------

    public static final String FIELD_PARTITION_ID = "partition_id";
    public static final String FIELD_DISTRICT_CODE = "district_code";
    public static final String FIELD_MODE = "mode";
    public static final String FIELD_REASON = "reason";
    /** The district's migration cutoff (SPICE export time), an ISO-8601 instant with an explicit offset. */
    public static final String FIELD_MIGRATION_CUTOFF = "migration_cutoff";
    /** Fields of a change ({@code PUT .../{partitionId}}): the partition is in the path. */
    public static final Set<String> REQUEST_FIELDS = Set.of(FIELD_DISTRICT_CODE, FIELD_MODE, FIELD_MIGRATION_CUTOFF, FIELD_REASON);
    /** Fields of a creation ({@code POST}): the partition is in the body. */
    public static final Set<String> CREATE_FIELDS = Set.of(FIELD_PARTITION_ID, FIELD_DISTRICT_CODE, FIELD_MODE, FIELD_MIGRATION_CUTOFF,
            FIELD_REASON);

    // ---- error codes of this API (the shared ones are SimpleAppIntegrationConstants') ----------------------------------

    /** A creation for a district that already has a gate: change it with PUT instead. */
    public static final String ERR_GATE_EXISTS = "GATE_EXISTS";

    // ---- gate modes (fhir-server DistrictGateMode) ------------------------------------------------------------------------

    public static final String MODE_LIVE = "LIVE";
    public static final String MODE_HOLD = "HOLD";
    public static final Set<String> MODES = Set.of(MODE_LIVE, MODE_HOLD);

    // ---- tables and values (shared with fhir-server) ----------------------------------------------------------------------

    /**
     * One row per district: the gate ({@code mode, mode_*}; mode NULL = no gate yet, counts as HOLD) and fhir-server's migration
     * cutoff ({@code migration_cutoff, cutoff_*}). user-service Flyway {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql}.
     */
    public static final String GATE_TABLE = "simple_app_district";
    public static final String OUTBOX_TABLE = "simple_app_integration_outbox";
    public static final String DISTRICT_TABLE = "district";
    public static final String OUTBOX_BLOCKED = "BLOCKED";
    public static final String OUTBOX_PENDING = "PENDING";

    /** What fhir-server writes into the {@code last_error} of a row the gate parked: {@code (partition:47)}. */
    public static final String MARKER_PREFIX = "(partition:";
    public static final String MARKER_SUFFIX = ")";
    /** What fhir-server writes into the {@code last_error} of a row held because the district has no cutoff: {@code (cutoff:47)}. */
    public static final String CUTOFF_MARKER_PREFIX = "(cutoff:";

    // ---- limits (the table's column sizes; fhir-server's DistrictGateConstants) --------------------------------------------

    public static final int MAX_DISTRICT_CODE_LENGTH = 50;
    public static final int MAX_REASON_LENGTH = 4000;
    public static final int MAX_ACTOR_LENGTH = 200;
    public static final int MAX_REQUEST_BYTES = 8192;

    /** The partition marker fhir-server writes for a row parked by the gate of {@code partitionId}. */
    public static String marker(int partitionId) {
        return MARKER_PREFIX + partitionId + MARKER_SUFFIX;
    }

    /** The marker fhir-server writes for a row held because {@code partitionId} has no migration cutoff (its DistrictCutoffConstants). */
    public static String cutoffMarker(int partitionId) {
        return CUTOFF_MARKER_PREFIX + partitionId + MARKER_SUFFIX;
    }
}

package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;

/**
 * <p>
 * JDBC access to the SimpleApp district row (user-service database, {@code simple_app_district} since user-service Flyway
 * {@code V2026_12_01_000__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql}): the gate mode and the migration cutoff of a district (their changes are audited in {@code audit_log}), and the outbox rows the
 * gate parked or the missing cutoff held. The same rows fhir-server's {@code DistrictGateService} and
 * {@code DistrictCutoffService} read. Call the writing methods inside one transaction (the service's).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
@Repository
public class SimpleAppDistrictGateRepository {

    /**
     * A stored district row: the gate ({@code mode} null = no gate decision yet, counts as HOLD) and the migration cutoff
     * ({@code migrationCutoff} null = none yet).
     */
    public record Gate(int partitionId, String districtCode, String mode, String updatedBy, String reason, Instant updatedAt,
                       Instant migrationCutoff, String cutoffUpdatedBy, String cutoffReason, Instant cutoffUpdatedAt) {

        /** A row with a gate and no cutoff. */
        public Gate(int partitionId, String districtCode, String mode, String updatedBy, String reason, Instant updatedAt) {
            this(partitionId, districtCode, mode, updatedBy, reason, updatedAt, null, null, null, null);
        }
    }

    /** The district columns under the names the API reports. */
    private static final String INSERT_GATE = "INSERT INTO " + SimpleAppDistrictGateConstants.GATE_TABLE;
    private static final String P_PARTITION_ID = "partitionId";
    private static final String P_REASON = "reason";
    private static final String COLUMNS = "partition_id, district_code, mode, mode_updated_by AS updated_by, mode_reason AS reason,"
            + " mode_updated_at AS updated_at, migration_cutoff, cutoff_updated_by, cutoff_reason, cutoff_updated_at";

    /** The district row, whether or not it has a gate yet (a row with only a cutoff has mode NULL). */
    private static final String FIND_SQL = "SELECT " + COLUMNS + " FROM " + SimpleAppDistrictGateConstants.GATE_TABLE
            + " WHERE partition_id = :partitionId";

    /** Locks the district row even when it has no gate yet, so it serialises with fhir-server's cutoff changes too. */
    private static final String FIND_FOR_UPDATE_SQL = FIND_SQL + " FOR UPDATE";

    /** Every district row (each has a gate, a cutoff or both: the table's CHECK). */
    private static final String FIND_ALL_SQL = "SELECT " + COLUMNS + " FROM " + SimpleAppDistrictGateConstants.GATE_TABLE
            + " ORDER BY partition_id";

    /** A given district code replaces the label; none keeps the existing one (as fhir-server's upsert does). The cutoff is untouched. */
    private static final String UPSERT_SQL = INSERT_GATE
            + " (partition_id, district_code, mode, mode_updated_by, mode_reason, mode_updated_at)"
            + " VALUES (:partitionId, :districtCode, :mode, :actor, :reason, now())"
            + " ON CONFLICT (partition_id) DO UPDATE SET district_code = COALESCE(EXCLUDED.district_code, "
            + SimpleAppDistrictGateConstants.GATE_TABLE + ".district_code), mode = EXCLUDED.mode, mode_updated_by = EXCLUDED.mode_updated_by,"
            + " mode_reason = EXCLUDED.mode_reason, mode_updated_at = now() RETURNING " + COLUMNS;

    /**
     * A creation: writes the gate only when the district has none yet (no row, or a row with only a cutoff). When the district
     * already has a gate nothing is written and no row is returned.
     */
    private static final String INSERT_IF_ABSENT_SQL = INSERT_GATE
            + " (partition_id, district_code, mode, mode_updated_by, mode_reason, mode_updated_at)"
            + " VALUES (:partitionId, :districtCode, :mode, :actor, :reason, now())"
            + " ON CONFLICT (partition_id) DO UPDATE SET district_code = COALESCE(EXCLUDED.district_code, "
            + SimpleAppDistrictGateConstants.GATE_TABLE + ".district_code), mode = EXCLUDED.mode, mode_updated_by = EXCLUDED.mode_updated_by,"
            + " mode_reason = EXCLUDED.mode_reason, mode_updated_at = now() WHERE " + SimpleAppDistrictGateConstants.GATE_TABLE
            + ".mode IS NULL RETURNING " + COLUMNS;

    /**
     * Sets the district's cutoff (inserting the row, with no gate decision, when it has none); the gate is untouched. The same
     * write as fhir-server's {@code DistrictCutoffRepository.upsert}.
     */
    private static final String UPSERT_CUTOFF_SQL = INSERT_GATE
            + " (partition_id, district_code, migration_cutoff, cutoff_updated_by, cutoff_reason, cutoff_updated_at)"
            + " VALUES (:partitionId, :districtCode, :cutoff, :actor, :reason, now())"
            + " ON CONFLICT (partition_id) DO UPDATE SET district_code = COALESCE(EXCLUDED.district_code, "
            + SimpleAppDistrictGateConstants.GATE_TABLE + ".district_code), migration_cutoff = EXCLUDED.migration_cutoff,"
            + " cutoff_updated_by = EXCLUDED.cutoff_updated_by, cutoff_reason = EXCLUDED.cutoff_reason, cutoff_updated_at = now()"
            + " RETURNING " + COLUMNS;


    /**
     * The same release as fhir-server's {@code requeueBlockedMentioning(marker)}: the gate's {@code (partition:N)} or the missing
     * cutoff's {@code (cutoff:N)}.
     */
    private static final String RELEASE_PARKED_SQL = "UPDATE " + SimpleAppDistrictGateConstants.OUTBOX_TABLE
            + " SET status = '" + SimpleAppDistrictGateConstants.OUTBOX_PENDING + "', retry_count = 0, next_retry_at = now(),"
            + " last_error = NULL, updated_at = now() WHERE status = '" + SimpleAppDistrictGateConstants.OUTBOX_BLOCKED + "'"
            + " AND position(CAST(:marker AS text) IN last_error) > 0";

    private static final String DISTRICT_NAME_SQL = "SELECT name FROM " + SimpleAppDistrictGateConstants.DISTRICT_TABLE
            + " WHERE code = :code AND is_deleted = false ORDER BY id LIMIT 1";

    private static final RowMapper<Gate> GATE_MAPPER = SimpleAppDistrictGateRepository::mapGate;

    private final NamedParameterJdbcTemplate jdbc;

    public SimpleAppDistrictGateRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /** The district row locked for a change (concurrent gate and cutoff changes of one district are serialised). */
    public Optional<Gate> findForUpdate(int partitionId) {
        return jdbc.query(FIND_FOR_UPDATE_SQL, new MapSqlParameterSource(P_PARTITION_ID, partitionId), GATE_MAPPER).stream().findFirst();
    }

    public List<Gate> findAll() {
        return jdbc.query(FIND_ALL_SQL, GATE_MAPPER);
    }

    public Gate upsert(int partitionId, String districtCode, String mode, String actor, String reason) {
        return jdbc.queryForObject(UPSERT_SQL, gateParams(partitionId, districtCode, mode, actor, reason), GATE_MAPPER);
    }

    /**
     * Creates the gate unless the district already has one; atomic, so of two concurrent creations only one succeeds.
     *
     * @return the created gate, or empty when the district already had a gate (nothing was written)
     */
    public Optional<Gate> insertIfAbsent(int partitionId, String districtCode, String mode, String actor, String reason) {
        return jdbc.query(INSERT_IF_ABSENT_SQL, gateParams(partitionId, districtCode, mode, actor, reason), GATE_MAPPER).stream().findFirst();
    }

    private static MapSqlParameterSource gateParams(int partitionId, String districtCode, String mode, String actor, String reason) {
        return new MapSqlParameterSource()
                .addValue(P_PARTITION_ID, partitionId)
                .addValue("districtCode", districtCode)
                .addValue("mode", mode)
                .addValue("actor", actor)
                .addValue(P_REASON, reason);
    }

    /**
     * Moves the outbox rows the gate of {@code partitionId} parked back to PENDING; fhir-server's worker re-checks every
     * other prerequisite before it sends them.
     *
     * @return the number of rows released
     */
    public int releaseParked(int partitionId) {
        return release(SimpleAppDistrictGateConstants.marker(partitionId));
    }

    /**
     * Moves the outbox rows held because the district had no migration cutoff back to PENDING; fhir-server's worker re-evaluates
     * them against the new cutoff.
     *
     * @return the number of rows released
     */
    public int releaseCutoffHeld(int partitionId) {
        return release(SimpleAppDistrictGateConstants.cutoffMarker(partitionId));
    }

    private int release(String marker) {
        return jdbc.update(RELEASE_PARKED_SQL, new MapSqlParameterSource("marker", marker));
    }

    /** Sets the district's migration cutoff; a given district code replaces the label, none keeps the existing one. */
    public Gate upsertCutoff(int partitionId, String districtCode, Instant cutoff, String actor, String reason) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue(P_PARTITION_ID, partitionId)
                .addValue("districtCode", districtCode)
                .addValue("cutoff", utc(cutoff))
                .addValue("actor", actor)
                .addValue(P_REASON, reason);
        return jdbc.queryForObject(UPSERT_CUTOFF_SQL, params, GATE_MAPPER);
    }

    /** The name of the district whose code is {@code partitionId} (UHIS partitions are keyed by district code). */
    public Optional<String> districtNameOf(int partitionId) {
        return jdbc.queryForList(DISTRICT_NAME_SQL, new MapSqlParameterSource("code", String.valueOf(partitionId)), String.class)
                .stream().findFirst();
    }

    /** A district row; {@code mode} is null when it has only a cutoff, {@code migrationCutoff} when it has only a gate. */
    private static Gate mapGate(ResultSet rs, int rowNum) throws SQLException {
        return new Gate(rs.getInt("partition_id"), rs.getString("district_code"), rs.getString("mode"), rs.getString("updated_by"),
                rs.getString(P_REASON), instant(rs, "updated_at"), instant(rs, "migration_cutoff"), rs.getString("cutoff_updated_by"),
                rs.getString("cutoff_reason"), instant(rs, "cutoff_updated_at"));
    }

    /** A timestamptz parameter, as fhir-server's cutoff repository binds it; null stays null. */
    private static OffsetDateTime utc(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
}

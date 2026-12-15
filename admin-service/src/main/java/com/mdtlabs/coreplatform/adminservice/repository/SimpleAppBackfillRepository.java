package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppBackfillConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;

/**
 * <p>
 * JDBC access to {@code simple_app_integration_backfill_run} in the user-service database: admin-service stores a REQUESTED run with
 * the requested district and the configured types and reads runs back; fhir-server's backfill job claims and works through them.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
@Repository
public class SimpleAppBackfillRepository {

    private static final String RUN = SimpleAppBackfillConstants.RUN_TABLE;
    private static final String COLUMNS = "run_id, status, resource_types, partition_ids, batch_size, max_batches, actor, reason, scanned,"
            + " created_rows, advanced_rows, unchanged_rows, skipped_deleted, skipped_invalid, held_by_district, mapping_unresolved,"
            + " skipped_baseline, skipped_no_cutoff, batches, last_error, started_at, updated_at, finished_at";
    private static final String SELECT_RUNS = "SELECT " + COLUMNS + " FROM " + RUN;
    private static final String P_PARTITIONS = "partitions";

    private static final String DISTRICT_NAME_SQL = "SELECT name FROM " + SimpleAppBackfillConstants.DISTRICT_TABLE
            + " WHERE code = :code AND is_deleted = false ORDER BY id LIMIT 1";
    private static final String HAS_CUTOFF_SQL = "SELECT EXISTS (SELECT 1 FROM " + SimpleAppBackfillConstants.DISTRICT_STATE_TABLE
            + " WHERE partition_id = :partition AND migration_cutoff IS NOT NULL)";
    /** A district's run that is waiting or being worked through. */
    private static final String ACTIVE_SQL = SELECT_RUNS + " WHERE partition_ids = :partitions"
            + " AND status IN ('" + SimpleAppBackfillConstants.STATUS_REQUESTED + "', '" + SimpleAppBackfillConstants.STATUS_RUNNING + "')"
            + " ORDER BY run_id LIMIT 1";
    private static final String INSERT_SQL = "INSERT INTO " + RUN + " (status, resource_types, partition_ids, batch_size, max_batches, actor,"
            + " reason) VALUES ('" + SimpleAppBackfillConstants.STATUS_REQUESTED + "', :types, :partitions, :batchSize, :maxBatches, :actor,"
            + " :reason) RETURNING " + COLUMNS;
    private static final String FIND_SQL = SELECT_RUNS + " WHERE run_id = :run";
    private static final String RECENT_SQL = SELECT_RUNS
            + " WHERE (CAST(:partitions AS text) IS NULL OR partition_ids = CAST(:partitions AS text)) ORDER BY run_id DESC LIMIT :limit";

    private static final RowMapper<SimpleAppBackfillRunResponse> MAPPER = SimpleAppBackfillRepository::mapRun;

    private final NamedParameterJdbcTemplate jdbc;

    public SimpleAppBackfillRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    public Optional<String> districtNameOf(int partitionId) {
        return jdbc.queryForList(DISTRICT_NAME_SQL, new MapSqlParameterSource("code", String.valueOf(partitionId)), String.class)
                .stream().findFirst();
    }

    /** Whether the district has a migration cutoff (needed to backfill clinical types). */
    public boolean hasCutoff(int partitionId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(HAS_CUTOFF_SQL, new MapSqlParameterSource("partition", partitionId), Boolean.class));
    }

    /** The district's REQUESTED or RUNNING run, if any. */
    public Optional<SimpleAppBackfillRunResponse> activeRun(int partitionId) {
        return jdbc.query(ACTIVE_SQL, new MapSqlParameterSource(P_PARTITIONS, String.valueOf(partitionId)), MAPPER).stream().findFirst();
    }

    /**
     * @param resourceTypes the types, written sorted and comma-separated as fhir-server writes a scope
     */
    public SimpleAppBackfillRunResponse insertRequested(int partitionId, List<String> resourceTypes, int batchSize, int maxBatches, String actor,
            String reason) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("types", String.join(SimpleAppBackfillConstants.LIST_SEPARATOR, resourceTypes.stream().sorted().toList()))
                .addValue(P_PARTITIONS, String.valueOf(partitionId))
                .addValue("batchSize", batchSize)
                .addValue("maxBatches", maxBatches)
                .addValue("actor", actor)
                .addValue("reason", reason);
        return jdbc.queryForObject(INSERT_SQL, params, MAPPER);
    }

    public Optional<SimpleAppBackfillRunResponse> find(long runId) {
        return jdbc.query(FIND_SQL, new MapSqlParameterSource("run", runId), MAPPER).stream().findFirst();
    }

    /** Newest first; {@code partitionId} null for every district. */
    public List<SimpleAppBackfillRunResponse> recent(Integer partitionId, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue(P_PARTITIONS, partitionId == null ? null : String.valueOf(partitionId))
                .addValue("limit", limit);
        return jdbc.query(RECENT_SQL, params, MAPPER);
    }

    private static SimpleAppBackfillRunResponse mapRun(ResultSet rs, int rowNum) throws SQLException {
        String partitions = rs.getString("partition_ids");
        Integer partition = partitions == null || partitions.contains(SimpleAppBackfillConstants.LIST_SEPARATOR) ? null
                : Integer.valueOf(partitions);
        return new SimpleAppBackfillRunResponse(rs.getLong("run_id"), partition,
                Arrays.asList(rs.getString("resource_types").split(SimpleAppBackfillConstants.LIST_SEPARATOR)), rs.getString("status"),
                rs.getInt("batch_size"), rs.getInt("max_batches"), rs.getString("actor"), rs.getString("reason"), rs.getLong("scanned"),
                rs.getLong("created_rows"), rs.getLong("advanced_rows"), rs.getLong("unchanged_rows"), rs.getLong("skipped_deleted"),
                rs.getLong("skipped_invalid"), rs.getLong("held_by_district"), rs.getLong("mapping_unresolved"), rs.getLong("skipped_baseline"),
                rs.getLong("skipped_no_cutoff"), rs.getLong("batches"), rs.getString("last_error"), text(rs.getTimestamp("started_at")),
                text(rs.getTimestamp("updated_at")), text(rs.getTimestamp("finished_at")));
    }

    private static String text(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().toString();
    }
}

package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;

/**
 * <p>
 * Read only: {@code simple_app_integration_outbox} rows for the outbox sync-status API, filtered by any of resource type,
 * resource id, district ({@code partition_id}), patient, category and status, one page at a time in {@code outbox_id} order. The table is
 * simple-integration-service's (user-service Flyway {@code V2026_12_08_002}, {@code V2026_12_16_000}, {@code V2026_12_16_001}); {@code (resource_type, resource_id)} is unique, so
 * type + id select at most one row. Nothing here writes.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 14, 2026
 */
@Repository
public class SimpleAppOutboxStatusRepository {

    /**
     * One outbox row as stored; {@code status} is the persisted outbox status (SUCCESS, FAILED, BLOCKED, ...).
     * {@code parentPatientId} and {@code resourceCategory} are null on a row processed before they were stored.
     */
    @SuppressWarnings("java:S107") // mirrors the persisted row
    public record OutboxRow(long outboxId, String resourceType, String resourceId, long resourceVersion, Long dispatchedVersion,
            String status, int retryCount, Instant nextRetryAt, String lastError, Integer partitionId, Instant createdAt,
            Instant updatedAt, String parentPatientId, String resourceCategory) {
    }

    /**
     * What to select; a null filter selects everything. {@code resourceCategories} are stored categories and {@code statuses}
     * outbox statuses (empty = any); the page is the rows after {@code afterOutboxId}, at most {@code limit}.
     */
    public record Filter(String resourceType, String resourceId, Integer partitionId, String parentPatientId,
            Set<String> resourceCategories, Set<String> statuses, long afterOutboxId, int limit) {
    }

    private static final String P_TYPE = "resourceType";
    private static final String P_ID = "resourceId";
    private static final String P_PARTITION = "partitionId";
    private static final String P_PARENT_PATIENT = "parentPatientId";
    private static final String P_CATEGORIES = "resourceCategories";
    private static final String P_STATUSES = "statuses";
    private static final String P_AFTER = "afterOutboxId";
    private static final String P_LIMIT = "limit";
    private static final String C_PARTITION_ID = "partition_id";
    private static final String C_DISPATCHED_VERSION = "dispatched_version";
    private static final String SELECT_SQL = "SELECT outbox_id, resource_type, resource_id, resource_version, dispatched_version,"
            + " status, retry_count, next_retry_at, last_error, partition_id, created_at, updated_at, parent_patient_id,"
            + " resource_category FROM "
            + SimpleAppDistrictGateConstants.OUTBOX_TABLE + " WHERE outbox_id > :" + P_AFTER;
    /* Fixed fragments, each added only when its filter is given; every value is a bound parameter. */
    private static final String AND_TYPE = " AND resource_type = :" + P_TYPE;
    private static final String AND_ID = " AND resource_id = :" + P_ID;
    private static final String AND_PARTITION = " AND partition_id = :" + P_PARTITION;
    private static final String AND_PARENT_PATIENT = " AND parent_patient_id = :" + P_PARENT_PATIENT;
    private static final String AND_CATEGORY = " AND resource_category IN (:" + P_CATEGORIES + ")";
    private static final String AND_STATUS = " AND status IN (:" + P_STATUSES + ")";
    private static final String PAGE_SQL = " ORDER BY outbox_id LIMIT :" + P_LIMIT;

    private final NamedParameterJdbcTemplate jdbc;

    public SimpleAppOutboxStatusRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /**
     * @param filter what to select and which page
     * @return the matching rows of that page, in {@code outbox_id} order; empty when none match
     */
    public List<OutboxRow> find(Filter filter) {
        StringBuilder sql = new StringBuilder(SELECT_SQL);
        MapSqlParameterSource params = new MapSqlParameterSource().addValue(P_AFTER, filter.afterOutboxId())
                .addValue(P_LIMIT, filter.limit());
        if (filter.resourceType() != null) {
            sql.append(AND_TYPE);
            params.addValue(P_TYPE, filter.resourceType());
        }
        if (filter.resourceId() != null) {
            sql.append(AND_ID);
            params.addValue(P_ID, filter.resourceId());
        }
        if (filter.partitionId() != null) {
            sql.append(AND_PARTITION);
            params.addValue(P_PARTITION, filter.partitionId());
        }
        if (filter.parentPatientId() != null) {
            sql.append(AND_PARENT_PATIENT);
            params.addValue(P_PARENT_PATIENT, filter.parentPatientId());
        }
        if (filter.resourceCategories() != null && !filter.resourceCategories().isEmpty()) {
            sql.append(AND_CATEGORY);
            params.addValue(P_CATEGORIES, filter.resourceCategories());
        }
        if (filter.statuses() != null && !filter.statuses().isEmpty()) {
            sql.append(AND_STATUS);
            params.addValue(P_STATUSES, filter.statuses());
        }
        return jdbc.query(sql.append(PAGE_SQL).toString(), params, (rs, rowNum) -> row(rs));
    }

    private static OutboxRow row(ResultSet rs) throws SQLException {
        long dispatched = rs.getLong(C_DISPATCHED_VERSION);
        Long dispatchedVersion = rs.wasNull() ? null : dispatched;
        int partition = rs.getInt(C_PARTITION_ID);
        Integer partitionId = rs.wasNull() ? null : partition;
        return new OutboxRow(rs.getLong("outbox_id"), rs.getString("resource_type"), rs.getString("resource_id"),
                rs.getLong("resource_version"), dispatchedVersion, rs.getString("status"), rs.getInt("retry_count"),
                instant(rs.getTimestamp("next_retry_at")), rs.getString("last_error"), partitionId,
                instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("updated_at")),
                rs.getString("parent_patient_id"), rs.getString("resource_category"));
    }

    private static Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}

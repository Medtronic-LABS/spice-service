package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppBatches;

/**
 * <p>
 * Reads which UHIS member the migration created for a SPICE patient, from {@code offline_sync} and its archive (read only;
 * offline-service owns both). The migration sent the SPICE patient id as {@code reference_id}.
 * </p>
 * <p>
 * Every read names the migration devices: phones store their own local ids in {@code reference_id}, so the same number from
 * another device is another person. Both tables are read in one statement, so a row the archive job is moving is seen once, and
 * every row of an id is in the same answer: a second member cannot be missed.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
@Repository
public class SpiceOfflineSyncRepository {

    private static final String P_IDS = "ids";
    private static final String P_DEVICES = "devices";
    private static final String P_TYPE = "type";
    private static final String P_STATUS = "status";
    private static final String C_REFERENCE_ID = "reference_id";
    private static final String C_FHIR_ID = "fhir_id";
    private static final String UNION = " UNION ";
    /** type and reference_id lead an index of both tables. */
    private static final String MEMBER_ROWS = " WHERE type = :type AND reference_id IN (:ids) AND is_deleted = false AND status = :status";
    private static final String FROM_MIGRATION_DEVICES = " AND device_id IN (:devices)";
    private static final String FROM_OTHER_DEVICES = " AND (device_id IS NULL OR device_id NOT IN (:devices))";
    private static final String SELECT_MEMBER = "SELECT reference_id, fhir_id FROM ";
    /** Never the fhir_id: such a row only explains why an id was not matched. */
    private static final String SELECT_REFERENCE = "SELECT reference_id FROM ";

    /** UNION, not UNION ALL: the same (reference_id, fhir_id) in both tables, or twice in one, is one row. */
    private static final String MEMBERS_SQL = SELECT_MEMBER + SimpleAppSpiceLinkConstants.OFFLINE_SYNC_TABLE + MEMBER_ROWS + FROM_MIGRATION_DEVICES
            + UNION + SELECT_MEMBER + SimpleAppSpiceLinkConstants.OFFLINE_SYNC_ARCHIVE_TABLE + MEMBER_ROWS + FROM_MIGRATION_DEVICES;
    private static final String OTHER_DEVICES_SQL = SELECT_REFERENCE + SimpleAppSpiceLinkConstants.OFFLINE_SYNC_TABLE + MEMBER_ROWS + FROM_OTHER_DEVICES
            + UNION + SELECT_REFERENCE + SimpleAppSpiceLinkConstants.OFFLINE_SYNC_ARCHIVE_TABLE + MEMBER_ROWS + FROM_OTHER_DEVICES;

    private final NamedParameterJdbcTemplate jdbc;

    public SpiceOfflineSyncRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /**
     * Every member the migration devices' successful records name for each SPICE patient id.
     *
     * @param deviceIds the migration devices; none means no answer, never "any device"
     * @param batchSize ids per query
     * @return the distinct member ids by SPICE patient id: empty when its records have no {@code fhir_id}, absent when it has no
     *         record
     */
    public Map<String, Set<String>> membersOf(Collection<String> spicePatientIds, Collection<String> deviceIds, int batchSize) {
        Map<String, Set<String>> members = new HashMap<>();
        if (deviceIds.isEmpty()) {
            return members;
        }
        for (List<String> chunk : SimpleAppBatches.chunks(spicePatientIds, batchSize)) {
            jdbc.query(MEMBERS_SQL, params(chunk, deviceIds), rs -> {
                Set<String> memberIds = members.computeIfAbsent(rs.getString(C_REFERENCE_ID), key -> new HashSet<>());
                String memberId = rs.getString(C_FHIR_ID);
                if (memberId != null && !memberId.isBlank()) {
                    memberIds.add(memberId.trim());
                }
            });
        }
        return members;
    }

    /** Which of the ids have a successful member record of a device that is not a migration device. For the report only. */
    public Set<String> idsFromOtherDevices(Collection<String> spicePatientIds, Collection<String> deviceIds, int batchSize) {
        Set<String> found = new HashSet<>();
        if (deviceIds.isEmpty()) {
            return found;
        }
        for (List<String> chunk : SimpleAppBatches.chunks(spicePatientIds, batchSize)) {
            found.addAll(jdbc.query(OTHER_DEVICES_SQL, params(chunk, deviceIds), (rs, row) -> rs.getString(C_REFERENCE_ID)));
        }
        return found;
    }

    private static MapSqlParameterSource params(List<String> ids, Collection<String> deviceIds) {
        return new MapSqlParameterSource(P_IDS, ids)
                .addValue(P_DEVICES, deviceIds)
                .addValue(P_TYPE, SimpleAppSpiceLinkConstants.OFFLINE_SYNC_TYPE_MEMBER)
                .addValue(P_STATUS, SimpleAppSpiceLinkConstants.OFFLINE_SYNC_STATUS_SUCCESS);
    }
}

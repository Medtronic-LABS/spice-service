package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SpiceLinkConflictException;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppBatches;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppBlockedRelease;

/**
 * <p>
 * The SPICE facility link's rows in {@code simple_app_facility_identity_map} and the UHIS health facilities of a district.
 * A match is written onto the facility's pending registration row when
 * it has one, then validated with the same identity rules as the facility mapping service. An upload never changes an active
 * mapping.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Repository
public class SpiceFacilityLinkRepository {

    /** A UHIS health facility of the district. */
    public record UhisFacility(long id, String name, String fhirId) {
    }

    /** An active (VALIDATED or CORRECTED) facility mapping. */
    public record ActiveFacility(String uhisFhirId, String simpleAppFacilityId) {
    }


    /** One identity-map row, before or after a status change. */
    public record RowSnapshot(long mappingId, String uhisFhirId, String legacyId, String simpleAppFacilityId, String status) {
    }

    /** A candidate promoted to VALIDATED, and the open registration rows that promotion closed. */
    public record Validation(RowSnapshot before, List<RowSnapshot> superseded) {
    }

    private static final String P_PARTITION = "partition";
    private static final String P_LEGACY = "legacy";
    private static final String P_UHIS = "uhis";
    private static final String P_SIMPLEAPP = "simpleApp";
    private static final String P_MAPPING = "mappingId";
    private static final String P_RESOURCE = "resourceId";
    private static final String C_MAPPING_ID = "mapping_id";
    private static final String P_IDS = "ids";
    private static final String UPDATE_MAP = "UPDATE " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE;
    private static final String UPDATE_MAP_SET_STATUS = UPDATE_MAP + " SET mapping_status = '";
    private static final String REQUEUE_BLOCKED = "UPDATE " + SimpleAppDistrictGateConstants.OUTBOX_TABLE
            + " SET status = '" + SimpleAppDistrictGateConstants.OUTBOX_PENDING
            + "', retry_count = 0, next_retry_at = now(), last_error = NULL, updated_at = now() WHERE ";
    private static final String ACTIVE = "mapping_status IN ('" + SimpleAppSpiceLinkConstants.MAPPING_VALIDATED + "', '"
            + SimpleAppSpiceLinkConstants.MAPPING_CORRECTED + "')";
    private static final String OPEN = "source = '" + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK + "' AND mapping_status IN ('"
            + SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE + "', '" + SimpleAppSpiceLinkConstants.OUTCOME_INVALID + "')";

    private static final String FACILITIES_SQL = "SELECT hf.id, hf.name, hf.fhir_id FROM " + SimpleAppSpiceFacilityConstants.HEALTH_FACILITY_TABLE
            + " hf JOIN " + SimpleAppSpiceFacilityConstants.DISTRICT_TABLE + " d ON d.id = hf.district_id WHERE d.code = :code"
            + " AND d.is_deleted = false AND hf.is_deleted = false AND hf.is_active = true";

    private static final String SAVE_LINE_SQL = "INSERT INTO " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE
            + " (uhis_fhir_id, spice_legacy_fhir_id, simpleapp_facility_id, mapping_status, error_code, error_message, source, partition_id)"
            + " VALUES (:uhis, :legacy, :simpleApp, :status, :errorCode, :errorMessage, '" + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK
            + "', :partition) ON CONFLICT (partition_id, spice_legacy_fhir_id) WHERE " + OPEN
            + " DO UPDATE SET uhis_fhir_id = EXCLUDED.uhis_fhir_id, simpleapp_facility_id = EXCLUDED.simpleapp_facility_id,"
            + " mapping_status = EXCLUDED.mapping_status, error_code = EXCLUDED.error_code, error_message = EXCLUDED.error_message,"
            + " updated_at = now() RETURNING mapping_id";

    private static final String PENDING_REGISTRATION_SQL = "SELECT mapping_id FROM " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE
            + " WHERE uhis_fhir_id = :uhis AND mapping_status = '" + SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE
            + "' AND simpleapp_registration_status IS NOT NULL AND simpleapp_facility_id IS NULL ORDER BY mapping_id LIMIT 1";

    private static final String FILL_PENDING_SQL = UPDATE_MAP
            + " SET spice_legacy_fhir_id = :legacy, simpleapp_facility_id = :simpleApp, source = '"
            + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK + "', partition_id = :partition, updated_at = now()"
            + " WHERE mapping_id = :mappingId AND mapping_status = '" + SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE
            + "' AND simpleapp_facility_id IS NULL";

    private static final String SUPERSEDE_OPEN_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.MAPPING_SUPERSEDED + "', updated_at = now()"
            + " WHERE partition_id = :partition AND spice_legacy_fhir_id = :legacy AND " + OPEN;

    private static final String ACTIVE_SQL = "SELECT uhis_fhir_id, simpleapp_facility_id FROM " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE
            + " WHERE ";

    private static final String ACTIVE_BY_ORGANIZATIONS_SQL = ACTIVE_SQL + "uhis_fhir_id IN (:ids) AND " + ACTIVE + " ORDER BY mapping_id";

    private static final String ACTIVE_BY_SIMPLEAPP_IDS_SQL = ACTIVE_SQL + "simpleapp_facility_id IN (:ids) AND " + ACTIVE;

    private static final String ACTIVE_BY_LEGACY_IDS_SQL = "SELECT spice_legacy_fhir_id, uhis_fhir_id, simpleapp_facility_id FROM "
            + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE + " WHERE spice_legacy_fhir_id IN (:ids) AND " + ACTIVE;

    private static final String LOCK_SQL = "SELECT mapping_id, uhis_fhir_id, spice_legacy_fhir_id, simpleapp_facility_id, mapping_status FROM "
            + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE + " WHERE mapping_id = :mappingId FOR UPDATE";

    private static final String OPEN_REGISTRATIONS_SQL = "SELECT mapping_id, uhis_fhir_id, spice_legacy_fhir_id, simpleapp_facility_id,"
            + " mapping_status FROM " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE
            + " WHERE uhis_fhir_id = :uhis AND mapping_status = '" + SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE
            + "' AND simpleapp_registration_status IS NOT NULL AND mapping_id <> :mappingId FOR UPDATE";

    private static final String VERSION_SQL = "SELECT resource_version FROM " + SimpleAppDistrictGateConstants.OUTBOX_TABLE
            + " WHERE resource_type = '" + SimpleAppSpiceFacilityConstants.ORGANIZATION_RESOURCE_TYPE + "' AND resource_id = :resourceId";

    private static final String VALIDATE_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.MAPPING_VALIDATED + "',"
            + " identity_confirmed_version = COALESCE(CAST(:confirmedVersion AS bigint), identity_confirmed_version),"
            + " error_code = NULL, error_message = NULL, updated_at = now() WHERE mapping_id = :mappingId";

    private static final String INVALID_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.OUTCOME_INVALID + "', error_code = :errorCode,"
            + " error_message = :errorMessage, updated_at = now() WHERE mapping_id = :mappingId";

    private static final String SUPERSEDE_ID_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.MAPPING_SUPERSEDED + "', updated_at = now() WHERE mapping_id = :mappingId";

    private static final String REQUEUE_OWN_SQL = REQUEUE_BLOCKED + "resource_type = '"
            + SimpleAppSpiceFacilityConstants.ORGANIZATION_RESOURCE_TYPE + "' AND resource_id = :resourceId AND status = '"
            + SimpleAppDistrictGateConstants.OUTBOX_BLOCKED + "'";

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate transactions;

    public SpiceFacilityLinkRepository(DataSource dataSource, PlatformTransactionManager transactionManager) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.transactions = new TransactionTemplate(transactionManager);
    }

    /** The active UHIS health facilities of the district whose code is {@code partitionId}. */
    public List<UhisFacility> facilitiesOfDistrict(int partitionId) {
        return jdbc.query(FACILITIES_SQL, new MapSqlParameterSource("code", String.valueOf(partitionId)),
                (rs, row) -> new UhisFacility(rs.getLong("id"), rs.getString("name"), rs.getString("fhir_id")));
    }

    /**
     * Each facility's earliest active mapping, {@code batchSize} references per query. A facility with none is absent from the
     * result.
     *
     * @param organizationReferences {@code Organization/<id>} references
     */
    public Map<String, ActiveFacility> activeByOrganizations(Collection<String> organizationReferences, int batchSize) {
        Map<String, ActiveFacility> earliest = new HashMap<>();
        for (List<String> chunk : SimpleAppBatches.chunks(organizationReferences, batchSize)) {
            for (ActiveFacility active : jdbc.query(ACTIVE_BY_ORGANIZATIONS_SQL, new MapSqlParameterSource(P_IDS, chunk), (rs, row) -> facility(rs))) {
                earliest.putIfAbsent(active.uhisFhirId(), active);
            }
        }
        return earliest;
    }

    /**
     * An active mapping of each id as SimpleApp facility id, or else as SPICE legacy id, {@code batchSize} ids per query. An id
     * no active mapping has is absent from the result.
     */
    public Map<String, ActiveFacility> activeBySimpleAppOrLegacy(Collection<String> simpleAppIds, int batchSize) {
        Map<String, ActiveFacility> owners = new HashMap<>();
        for (List<String> chunk : SimpleAppBatches.chunks(simpleAppIds, batchSize)) {
            for (ActiveFacility active : jdbc.query(ACTIVE_BY_SIMPLEAPP_IDS_SQL, new MapSqlParameterSource(P_IDS, chunk), (rs, row) -> facility(rs))) {
                owners.putIfAbsent(active.simpleAppFacilityId(), active);
            }
            List<String> unowned = chunk.stream().filter(id -> !owners.containsKey(id)).toList();
            if (!unowned.isEmpty()) {
                for (Map.Entry<String, ActiveFacility> owned : jdbc.query(ACTIVE_BY_LEGACY_IDS_SQL, new MapSqlParameterSource(P_IDS, unowned),
                        (rs, row) -> Map.entry(rs.getString("spice_legacy_fhir_id"), facility(rs)))) {
                    owners.putIfAbsent(owned.getKey(), owned.getValue());
                }
            }
        }
        return owners;
    }

    /**
     * Stores one SPICE site's result as its open row.
     *
     * @param uhisFhirId {@code Organization/<id>}, or null when no UHIS facility was found
     * @throws DuplicateKeyException when another unique index refuses the row
     */
    public long saveLine(int partitionId, String spiceLegacyFhirId, String uhisFhirId, String simpleAppFacilityId, String status,
            String errorCode, String errorMessage) {
        MapSqlParameterSource params = new MapSqlParameterSource().addValue(P_UHIS, uhisFhirId).addValue(P_LEGACY, spiceLegacyFhirId)
                .addValue(P_SIMPLEAPP, simpleAppFacilityId).addValue("status", status).addValue("errorCode", errorCode)
                .addValue("errorMessage", errorMessage).addValue(P_PARTITION, partitionId);
        List<Long> ids = jdbc.query(SAVE_LINE_SQL, params, (rs, row) -> rs.getLong(C_MAPPING_ID));
        if (ids.isEmpty()) {
            throw new IllegalStateException("The SPICE site was not stored");
        }
        return ids.get(0);
    }

    /**
     * Puts a matched SPICE site on the facility's pending registration row, closing the site's earlier open row first.
     * Empty when the facility has no pending registration row.
     */
    public Optional<Long> fillPendingRegistration(int partitionId, String uhisFhirId, String spiceLegacyFhirId, String simpleAppFacilityId) {
        return transactions.execute(status -> {
            Optional<Long> pending = jdbc.query(PENDING_REGISTRATION_SQL, new MapSqlParameterSource(P_UHIS, uhisFhirId),
                    (rs, row) -> rs.getLong(C_MAPPING_ID)).stream().findFirst();
            if (pending.isEmpty()) {
                return Optional.empty();
            }
            supersedeOpen(partitionId, spiceLegacyFhirId);
            int filled = jdbc.update(FILL_PENDING_SQL, new MapSqlParameterSource().addValue(P_LEGACY, spiceLegacyFhirId)
                    .addValue(P_SIMPLEAPP, simpleAppFacilityId).addValue(P_PARTITION, partitionId).addValue(P_MAPPING, pending.get()));
            return filled == 1 ? pending : Optional.empty();
        });
    }

    /** Closes the SPICE site's open row. */
    public int supersedeOpen(int partitionId, String spiceLegacyFhirId) {
        return jdbc.update(SUPERSEDE_OPEN_SQL, new MapSqlParameterSource().addValue(P_PARTITION, partitionId).addValue(P_LEGACY, spiceLegacyFhirId));
    }

    /**
     * Promotes a CANDIDATE to VALIDATED, closes the facility's other open registration rows, and re-queues the facility's own
     * blocked outbox row.
     *
     * @throws SpiceLinkConflictException when the identity rules refuse it
     * @throws DuplicateKeyException when a unique index refuses the active row
     */
    public Validation validate(long mappingId) {
        return transactions.execute(status -> {
            RowSnapshot row = lock(mappingId);
            if (SimpleAppSpiceLinkConstants.MAPPING_VALIDATED.equals(row.status())) {
                return new Validation(row, List.of());
            }
            if (!SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE.equals(row.status())) {
                throw conflict("only a CANDIDATE can be validated, this one is " + row.status());
            }
            if (row.simpleAppFacilityId() == null) {
                throw conflict("it has no SimpleApp facility id");
            }
            if (activeOtherThan(row.uhisFhirId(), mappingId)) {
                throw conflict("the facility already has an active mapping");
            }
            refuseOwnedByAnother(row);
            Long version = confirmedVersion(row.uhisFhirId());
            jdbc.update(VALIDATE_SQL, new MapSqlParameterSource().addValue(P_MAPPING, mappingId).addValue("confirmedVersion", version));
            List<RowSnapshot> superseded = closeOpenRegistrations(row.uhisFhirId(), mappingId);
            requeueOwn(row.uhisFhirId());
            return new Validation(row, superseded);
        });
    }

    /** Rejects a mapping. A superseded row is history and is refused. */
    public RowSnapshot markInvalid(long mappingId, String errorCode, String errorMessage) {
        return transactions.execute(status -> {
            RowSnapshot row = lock(mappingId);
            if (SimpleAppSpiceLinkConstants.MAPPING_SUPERSEDED.equals(row.status())) {
                throw conflict("a superseded mapping is history");
            }
            if (SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(row.status())) {
                return row;
            }
            jdbc.update(INVALID_SQL, new MapSqlParameterSource().addValue(P_MAPPING, mappingId).addValue("errorCode", errorCode)
                    .addValue("errorMessage", errorMessage));
            return row;
        });
    }
    /**
     * Moves every BLOCKED outbox row parked on any of these facilities back to PENDING, {@code batchSize} facilities per statement.
     *
     * @param organizationReferences {@code Organization/<id>} references
     * @return the number of rows re-queued
     */
    public int requeueParkedOn(Collection<String> organizationReferences, int batchSize) {
        return SimpleAppBlockedRelease.release(jdbc,
                organizationReferences.stream().map(SimpleAppSpiceFacilityConstants::blockerMarker).toList(), batchSize);
    }

    private boolean activeOtherThan(String uhisFhirId, long mappingId) {
        return !jdbc.query(ACTIVE_SQL + "uhis_fhir_id = :uhis AND " + ACTIVE + " AND mapping_id <> :mappingId",
                new MapSqlParameterSource().addValue(P_UHIS, uhisFhirId).addValue(P_MAPPING, mappingId), (rs, row) -> facility(rs)).isEmpty();
    }

    private void refuseOwnedByAnother(RowSnapshot row) {
        Optional<ActiveFacility> owner = first(jdbc.query(ACTIVE_SQL + "simpleapp_facility_id = :simpleApp AND " + ACTIVE,
                new MapSqlParameterSource(P_SIMPLEAPP, row.simpleAppFacilityId()), (rs, i) -> facility(rs)));
        if (owner.isPresent() && !owner.get().uhisFhirId().equals(row.uhisFhirId())) {
            throw conflict("the SimpleApp facility is already mapped to another UHIS facility");
        }
        if (row.legacyId() == null) {
            return;
        }
        Optional<ActiveFacility> legacyOwner = first(jdbc.query(ACTIVE_SQL + "spice_legacy_fhir_id = :legacy AND " + ACTIVE,
                new MapSqlParameterSource(P_LEGACY, row.legacyId()), (rs, i) -> facility(rs)));
        if (legacyOwner.isPresent() && !legacyOwner.get().uhisFhirId().equals(row.uhisFhirId())) {
            throw conflict("the legacy SPICE facility is already mapped to another UHIS facility");
        }
    }

    private Long confirmedVersion(String uhisFhirId) {
        String id = uhisFhirId.substring(SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX.length());
        List<Long> versions = jdbc.query(VERSION_SQL, new MapSqlParameterSource(P_RESOURCE, id),
                (rs, row) -> rs.getObject("resource_version", Long.class));
        return versions.isEmpty() ? null : versions.get(0);
    }

    private List<RowSnapshot> closeOpenRegistrations(String uhisFhirId, long keepMappingId) {
        List<RowSnapshot> open = jdbc.query(OPEN_REGISTRATIONS_SQL, new MapSqlParameterSource().addValue(P_UHIS, uhisFhirId).addValue(P_MAPPING, keepMappingId),
                (rs, row) -> snapshot(rs));
        List<RowSnapshot> closed = new ArrayList<>();
        for (RowSnapshot row : open) {
            jdbc.update(SUPERSEDE_ID_SQL, new MapSqlParameterSource(P_MAPPING, row.mappingId()));
            closed.add(row);
        }
        return closed;
    }

    private void requeueOwn(String uhisFhirId) {
        String id = uhisFhirId.substring(SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX.length());
        jdbc.update(REQUEUE_OWN_SQL, new MapSqlParameterSource(P_RESOURCE, id));
    }

    private RowSnapshot lock(long mappingId) {
        List<RowSnapshot> rows = jdbc.query(LOCK_SQL, new MapSqlParameterSource(P_MAPPING, mappingId), (rs, row) -> snapshot(rs));
        if (rows.isEmpty()) {
            throw conflict("the mapping was not found");
        }
        return rows.get(0);
    }

    private static ActiveFacility facility(ResultSet rs) throws SQLException {
        return new ActiveFacility(rs.getString("uhis_fhir_id"), rs.getString("simpleapp_facility_id"));
    }

    private static RowSnapshot snapshot(ResultSet rs) throws SQLException {
        return new RowSnapshot(rs.getLong(C_MAPPING_ID), rs.getString("uhis_fhir_id"), rs.getString("spice_legacy_fhir_id"),
                rs.getString("simpleapp_facility_id"), rs.getString("mapping_status"));
    }

    private static <T> Optional<T> first(List<T> rows) {
        return rows.stream().findFirst();
    }

    private static SpiceLinkConflictException conflict(String why) {
        return new SpiceLinkConflictException(why);
    }
}

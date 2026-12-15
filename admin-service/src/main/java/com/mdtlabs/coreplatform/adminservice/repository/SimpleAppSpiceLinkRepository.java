package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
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

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SpiceLinkConflictException;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppBatches;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppBlockedRelease;

/**
 * <p>
 * The SPICE patient link's rows in {@code simple_app_patient_identity_map}. A live upload keeps at most one open row per SPICE patient and district; an upload updates that row and never an active
 * mapping. Validating a candidate uses the same identity rules as the mapping service: an active patient, SimpleApp id or
 * SPICE legacy id is a conflict, and the rows parked on that patient are re-queued in the same transaction.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Repository
public class SimpleAppSpiceLinkRepository {

    /** An active (VALIDATED or CORRECTED) mapping. */
    public record ActiveLink(String uhisFhirId, String simpleAppPatientId) {
    }


    /** The locked identity-map row a validation reads. */
    private record Locked(long mappingId, String uhisFhirId, String legacyId, String simpleAppPatientId, String status, String errorCode) {
    }

    private static final String P_PARTITION = "partition";
    private static final String P_LEGACY = "legacy";
    private static final String P_UHIS = "uhis";
    private static final String P_SIMPLEAPP = "simpleApp";
    private static final String P_MAPPING = "mappingId";
    private static final String P_IDS = "ids";
    private static final String C_UHIS_FHIR_ID = "uhis_fhir_id";
    private static final String C_LEGACY_ID = "spice_legacy_fhir_id";
    private static final String UPDATE_MAP_SET_STATUS = "UPDATE " + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE
            + " SET mapping_status = '";
    private static final String SELECT_ACTIVE_LINK = "SELECT uhis_fhir_id, simpleapp_patient_id FROM "
            + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE;
    private static final String ACTIVE = "mapping_status IN ('" + SimpleAppSpiceLinkConstants.MAPPING_VALIDATED + "', '"
            + SimpleAppSpiceLinkConstants.MAPPING_CORRECTED + "')";
    private static final String OPEN = "source = '" + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK + "' AND mapping_status IN ('"
            + SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE + "', '" + SimpleAppSpiceLinkConstants.OUTCOME_INVALID + "')";

    private static final String SAVE_LINE_SQL = "INSERT INTO " + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE
            + " (uhis_fhir_id, spice_legacy_fhir_id, simpleapp_patient_id, mapping_status, error_code, error_message, source, partition_id)"
            + " VALUES (:uhis, :legacy, :simpleApp, :status, :errorCode, :errorMessage, '" + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK
            + "', :partition) ON CONFLICT (partition_id, spice_legacy_fhir_id) WHERE " + OPEN
            + " DO UPDATE SET uhis_fhir_id = EXCLUDED.uhis_fhir_id, simpleapp_patient_id = EXCLUDED.simpleapp_patient_id,"
            + " mapping_status = EXCLUDED.mapping_status, error_code = EXCLUDED.error_code, error_message = EXCLUDED.error_message,"
            + " updated_at = now() RETURNING mapping_id";

    private static final String SUPERSEDE_OPEN_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.MAPPING_SUPERSEDED + "', updated_at = now()"
            + " WHERE partition_id = :partition AND spice_legacy_fhir_id = :legacy AND " + OPEN;

    private static final String ACTIVE_BY_PATIENT_SQL = SELECT_ACTIVE_LINK + " WHERE uhis_fhir_id = :uhis AND " + ACTIVE;

    private static final String ACTIVE_BY_LEGACY_SQL = SELECT_ACTIVE_LINK + " WHERE spice_legacy_fhir_id = :legacy AND " + ACTIVE;

    private static final String ACTIVE_BY_SIMPLEAPP_SQL = SELECT_ACTIVE_LINK + " WHERE simpleapp_patient_id = :simpleApp AND " + ACTIVE;

    private static final String ACTIVE_BY_PATIENTS_SQL = SELECT_ACTIVE_LINK + " WHERE uhis_fhir_id IN (:ids) AND " + ACTIVE;

    private static final String ACTIVE_BY_LEGACY_IDS_SQL = "SELECT spice_legacy_fhir_id, uhis_fhir_id, simpleapp_patient_id FROM "
            + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE + " WHERE spice_legacy_fhir_id IN (:ids) AND " + ACTIVE;

    private static final String ACTIVE_BY_SIMPLEAPP_IDS_SQL = SELECT_ACTIVE_LINK + " WHERE simpleapp_patient_id IN (:ids) AND " + ACTIVE;

    private static final String LOCK_SQL = "SELECT mapping_id, uhis_fhir_id, spice_legacy_fhir_id, simpleapp_patient_id, mapping_status,"
            + " error_code FROM " + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE + " WHERE mapping_id = :mappingId FOR UPDATE";

    private static final String VALIDATE_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.MAPPING_VALIDATED + "', error_code = NULL, error_message = NULL,"
            + " updated_at = now() WHERE mapping_id = :mappingId";

    private static final String INVALID_SQL = UPDATE_MAP_SET_STATUS + SimpleAppSpiceLinkConstants.OUTCOME_INVALID + "', error_code = :errorCode,"
            + " error_message = :errorMessage, updated_at = now() WHERE mapping_id = :mappingId";

    private static final String PUSH_FAILED_SQL = "SELECT uhis_fhir_id FROM " + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE
            + " WHERE partition_id = :partition AND " + OPEN + " AND mapping_status = '" + SimpleAppSpiceLinkConstants.OUTCOME_INVALID
            + "' AND error_code = '" + SimpleAppSpiceLinkConstants.OUTCOME_SPICE_PUSH_FAILED + "' AND uhis_fhir_id IS NOT NULL"
            + " ORDER BY uhis_fhir_id";

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate transactions;

    public SimpleAppSpiceLinkRepository(DataSource dataSource, PlatformTransactionManager transactionManager) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.transactions = new TransactionTemplate(transactionManager);
    }

    /**
     * The patient's single active mapping, or empty when it has none or, inconsistently, several.
     *
     * @param patientReference {@code Patient/<id>}
     */
    public Optional<ActiveLink> activeByPatient(String patientReference) {
        List<ActiveLink> rows = jdbc.query(ACTIVE_BY_PATIENT_SQL, new MapSqlParameterSource(P_UHIS, patientReference),
                (rs, row) -> link(rs));
        return rows.size() == 1 ? Optional.of(rows.get(0)) : Optional.empty();
    }

    /**
     * {@link #activeByPatient} for many patients, {@code batchSize} references per query: a patient with no or, inconsistently,
     * several active mappings is absent from the result.
     *
     * @param patientReferences {@code Patient/<id>} references
     * @return the single active mapping, by patient reference
     */
    public Map<String, ActiveLink> activeByPatients(Collection<String> patientReferences, int batchSize) {
        Map<String, ActiveLink> single = new HashMap<>();
        Map<String, Integer> found = new HashMap<>();
        for (List<String> chunk : SimpleAppBatches.chunks(patientReferences, batchSize)) {
            for (ActiveLink link : jdbc.query(ACTIVE_BY_PATIENTS_SQL, new MapSqlParameterSource(P_IDS, chunk), (rs, row) -> link(rs))) {
                single.put(link.uhisFhirId(), link);
                found.merge(link.uhisFhirId(), 1, Integer::sum);
            }
        }
        found.forEach((reference, count) -> {
            if (count > 1) {
                single.remove(reference);
            }
        });
        return single;
    }

    /**
     * The active mapping that already owns each id as SPICE legacy id, or else as SimpleApp patient id, {@code batchSize} ids
     * per query. An id no active mapping owns is absent from the result.
     */
    public Map<String, ActiveLink> activeByLegacyOrSimpleApp(Collection<String> legacyIds, int batchSize) {
        Map<String, ActiveLink> owners = new HashMap<>();
        for (List<String> chunk : SimpleAppBatches.chunks(legacyIds, batchSize)) {
            for (Map.Entry<String, ActiveLink> owned : jdbc.query(ACTIVE_BY_LEGACY_IDS_SQL, new MapSqlParameterSource(P_IDS, chunk),
                    (rs, row) -> Map.entry(rs.getString(C_LEGACY_ID), link(rs)))) {
                owners.putIfAbsent(owned.getKey(), owned.getValue());
            }
            List<String> unowned = chunk.stream().filter(id -> !owners.containsKey(id)).toList();
            if (!unowned.isEmpty()) {
                for (ActiveLink link : jdbc.query(ACTIVE_BY_SIMPLEAPP_IDS_SQL, new MapSqlParameterSource(P_IDS, unowned), (rs, row) -> link(rs))) {
                    owners.putIfAbsent(link.simpleAppPatientId(), link);
                }
            }
        }
        return owners;
    }

    /**
     * Stores one SPICE patient's open row, or updates the existing one.
     *
     * @param uhisFhirId {@code Patient/<id>}, or null when no UHIS patient was found
     * @return the row's mapping id
     * @throws DuplicateKeyException when another unique index refuses the row
     */
    public long saveLine(int partitionId, String spiceLegacyFhirId, String uhisFhirId, String simpleAppPatientId, String status,
            String errorCode, String errorMessage) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue(P_UHIS, uhisFhirId)
                .addValue(P_LEGACY, spiceLegacyFhirId)
                .addValue(P_SIMPLEAPP, simpleAppPatientId)
                .addValue("status", status)
                .addValue("errorCode", errorCode)
                .addValue("errorMessage", errorMessage)
                .addValue(P_PARTITION, partitionId);
        List<Long> ids = jdbc.query(SAVE_LINE_SQL, params, (rs, row) -> rs.getLong("mapping_id"));
        if (ids.isEmpty()) {
            throw new IllegalStateException("The SPICE patient was not stored");
        }
        return ids.get(0);
    }

    /** Closes the SPICE patient's open row. An active mapping is not touched. */
    public int supersedeOpen(int partitionId, String spiceLegacyFhirId) {
        return jdbc.update(SUPERSEDE_OPEN_SQL, new MapSqlParameterSource().addValue(P_PARTITION, partitionId).addValue(P_LEGACY, spiceLegacyFhirId));
    }

    /**
     * Promotes a CANDIDATE to VALIDATED. The outbox rows parked on the patient are released by {@link #requeueParkedOn}, once for
     * the whole upload.
     *
     * @throws SpiceLinkConflictException when the identity rules refuse it
     * @throws DuplicateKeyException when a unique index refuses the active row
     */
    public void validate(long mappingId) {
        transactions.executeWithoutResult(status -> {
            Locked row = lock(mappingId);
            if (SimpleAppSpiceLinkConstants.MAPPING_VALIDATED.equals(row.status())) {
                return;
            }
            if (!SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE.equals(row.status())) {
                throw conflict("only a CANDIDATE can be validated, this one is " + row.status());
            }
            if (row.simpleAppPatientId() == null) {
                throw conflict("it has no SimpleApp patient id");
            }
            if (activeByPatient(row.uhisFhirId()).isPresent()) {
                throw conflict("the patient already has an active mapping");
            }
            if (first(jdbc.query(ACTIVE_BY_SIMPLEAPP_SQL, new MapSqlParameterSource(P_SIMPLEAPP, row.simpleAppPatientId()),
                    (rs, i) -> link(rs))).isPresent()) {
                throw conflict("the SimpleApp patient is already mapped to another UHIS patient");
            }
            if (row.legacyId() != null && first(jdbc.query(ACTIVE_BY_LEGACY_SQL, new MapSqlParameterSource(P_LEGACY, row.legacyId()),
                    (rs, i) -> link(rs))).isPresent()) {
                throw conflict("the SPICE legacy patient is already mapped to another UHIS patient");
            }
            jdbc.update(VALIDATE_SQL, new MapSqlParameterSource(P_MAPPING, mappingId));
        });
    }

    /** Rejects a mapping. A superseded row is history and is refused. */
    public void markInvalid(long mappingId, String errorCode, String errorMessage) {
        transactions.executeWithoutResult(status -> {
            Locked row = lock(mappingId);
            if (SimpleAppSpiceLinkConstants.MAPPING_SUPERSEDED.equals(row.status())) {
                throw conflict("a superseded mapping is history");
            }
            if (SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(row.status()) && errorCode.equals(row.errorCode())) {
                return;
            }
            jdbc.update(INVALID_SQL, new MapSqlParameterSource().addValue(P_MAPPING, mappingId).addValue("errorCode", errorCode)
                    .addValue("errorMessage", errorMessage));
        });
    }

    /** The UHIS patients ({@code Patient/<id>}) of the district recorded SPICE_PUSH_FAILED. */
    public List<String> pushFailedPatientsOf(int partitionId) {
        return jdbc.query(PUSH_FAILED_SQL, new MapSqlParameterSource(P_PARTITION, partitionId), (rs, row) -> rs.getString(C_UHIS_FHIR_ID));
    }
    /**
     * Moves every BLOCKED outbox row parked on any of these patients back to PENDING, {@code batchSize} patients per statement.
     *
     * @param patientReferences {@code Patient/<id>} references
     * @return the number of rows re-queued
     */
    public int requeueParkedOn(Collection<String> patientReferences, int batchSize) {
        return SimpleAppBlockedRelease.release(jdbc, patientReferences.stream().map(SimpleAppSpiceLinkConstants::blockerMarker).toList(),
                batchSize);
    }

    private Locked lock(long mappingId) {
        List<Locked> rows = jdbc.query(LOCK_SQL, new MapSqlParameterSource(P_MAPPING, mappingId), (rs, row) -> new Locked(rs.getLong("mapping_id"),
                rs.getString(C_UHIS_FHIR_ID), rs.getString(C_LEGACY_ID), rs.getString("simpleapp_patient_id"),
                rs.getString("mapping_status"), rs.getString("error_code")));
        if (rows.isEmpty()) {
            throw conflict("the mapping was not found");
        }
        return rows.get(0);
    }

    private static ActiveLink link(ResultSet rs) throws SQLException {
        return new ActiveLink(rs.getString(C_UHIS_FHIR_ID), rs.getString("simpleapp_patient_id"));
    }

    private static SpiceLinkConflictException conflict(String why) {
        return new SpiceLinkConflictException(why);
    }

    private static <T> Optional<T> first(List<T> rows) {
        return rows.stream().findFirst();
    }
}

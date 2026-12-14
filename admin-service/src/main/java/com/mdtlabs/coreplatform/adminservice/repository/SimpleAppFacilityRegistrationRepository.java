package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants;

/**
 * <p>
 * JDBC access to the SimpleApp registration columns of the facility identity map (user-service database, admin-service's own
 * database) and to the UHIS health facility being registered. admin-service writes the pending row and the operator's
 * registration; fhir-server's facility registration job validates a registered row and owns every other mapping change.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
@Repository
public class SimpleAppFacilityRegistrationRepository {

    /** The UHIS health facility that has this FHIR Organization id. */
    public record Facility(long id, String name, String districtCode) {
    }

    /** One current (not SUPERSEDED) mapping row of the facility. */
    public record Row(long mappingId, String simpleAppFacilityId, String mappingStatus, String registrationStatus,
            String registrationUpdatedBy, String registrationReason, String registrationUpdatedAt, String errorCode, String errorMessage) {
    }

    /** The facility's open registration row (CANDIDATE with a registration status). */
    public record OpenRegistration(long mappingId, String simpleAppFacilityId, String registrationStatus) {
    }

    private static final String MAP = SimpleAppFacilityRegistrationConstants.MAP_TABLE;
    private static final String CANDIDATE = "'" + SimpleAppFacilityRegistrationConstants.MAPPING_CANDIDATE + "'";
    private static final String P_REFERENCE = "reference";
    private static final String P_MAPPING_ID = "mappingId";
    private static final String P_SIMPLEAPP_ID = "simpleAppId";
    private static final String P_ACTOR = "actor";
    private static final String P_REASON = "reason";
    private static final String COL_MAPPING_ID = "mapping_id";
    private static final String COL_SIMPLEAPP_ID = "simpleapp_facility_id";
    private static final String COL_REGISTRATION_STATUS = "simpleapp_registration_status";

    private static final String FACILITY_SQL = "SELECT hf.id, hf.name, d.code AS district_code FROM "
            + SimpleAppFacilityRegistrationConstants.HEALTH_FACILITY_TABLE + " hf LEFT JOIN "
            + SimpleAppFacilityRegistrationConstants.DISTRICT_TABLE + " d ON d.id = hf.district_id"
            + " WHERE hf.fhir_id = :fhirId AND hf.is_deleted = false ORDER BY hf.id LIMIT 1";

    private static final String CURRENT_ROWS_SQL = "SELECT mapping_id, simpleapp_facility_id, mapping_status,"
            + " simpleapp_registration_status, registration_updated_by, registration_reason, registration_updated_at, error_code,"
            + " error_message FROM " + MAP + " WHERE uhis_fhir_id = :reference AND mapping_status <> '"
            + SimpleAppFacilityRegistrationConstants.MAPPING_SUPERSEDED + "' ORDER BY mapping_id";

    private static final String ACTIVE_OWNER_SQL = "SELECT uhis_fhir_id FROM " + MAP + " WHERE simpleapp_facility_id = :simpleAppId"
            + " AND mapping_status IN (" + SimpleAppFacilityRegistrationConstants.ACTIVE_MAPPING_STATUSES + ") LIMIT 1";

    private static final String OPEN_REGISTRATION_SQL = "SELECT mapping_id, simpleapp_facility_id, simpleapp_registration_status FROM "
            + MAP + " WHERE uhis_fhir_id = :reference AND mapping_status = " + CANDIDATE
            + " AND simpleapp_registration_status IS NOT NULL FOR UPDATE";

    private static final String MARK_REGISTERED_SQL = "UPDATE " + MAP + " SET simpleapp_facility_id = :simpleAppId,"
            + " simpleapp_registration_status = '" + SimpleAppFacilityRegistrationConstants.STATUS_SUCCESS + "',"
            + " registration_updated_by = :actor, registration_reason = :reason, registration_updated_at = now(), updated_at = now()"
            + " WHERE mapping_id = :mappingId AND mapping_status = " + CANDIDATE;

    private static final String INSERT_REGISTERED_SQL = "INSERT INTO " + MAP + " (uhis_fhir_id, simpleapp_facility_id, mapping_status,"
            + " simpleapp_registration_status, registration_updated_by, registration_reason, registration_updated_at)"
            + " VALUES (:reference, :simpleAppId, " + CANDIDATE + ", '"
            + SimpleAppFacilityRegistrationConstants.STATUS_SUCCESS + "', :actor, :reason, now()) RETURNING mapping_id";


    /**
     * The pending row. Nothing is written when the facility already has an active mapping
     * or an open registration row (a repeated call, or a race lost on the one-open-registration index).
     */
    private static final String RECORD_CREATED_SQL = "INSERT INTO " + MAP + " (uhis_fhir_id, mapping_status,"
            + " simpleapp_registration_status, registration_updated_by, registration_reason, registration_updated_at)"
            + " SELECT :reference, " + CANDIDATE + ", '" + SimpleAppFacilityRegistrationConstants.STATUS_FAILURE
            + "', :actor, :reason, now() WHERE NOT EXISTS (SELECT 1 FROM " + MAP + " m WHERE m.uhis_fhir_id = :reference"
            + " AND (m.mapping_status IN (" + SimpleAppFacilityRegistrationConstants.ACTIVE_MAPPING_STATUSES + ")"
            + " OR (m.mapping_status = " + CANDIDATE + " AND m.simpleapp_registration_status IS NOT NULL)))"
            + " ON CONFLICT DO NOTHING RETURNING mapping_id";

    private final NamedParameterJdbcTemplate jdbc;

    public SimpleAppFacilityRegistrationRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    public Optional<Facility> findFacility(String fhirId) {
        return jdbc.query(FACILITY_SQL, new MapSqlParameterSource("fhirId", fhirId),
                (rs, i) -> new Facility(rs.getLong("id"), rs.getString("name"), rs.getString("district_code"))).stream().findFirst();
    }

    /** Every mapping row of the facility except history, oldest first. */
    public List<Row> currentRows(String reference) {
        return jdbc.query(CURRENT_ROWS_SQL, new MapSqlParameterSource(P_REFERENCE, reference), SimpleAppFacilityRegistrationRepository::mapRow);
    }

    /** The UHIS facility whose active mapping already uses this SimpleApp facility id, if any. */
    public Optional<String> findActiveOwner(String simpleAppFacilityId) {
        return jdbc.queryForList(ACTIVE_OWNER_SQL, new MapSqlParameterSource(P_SIMPLEAPP_ID, simpleAppFacilityId), String.class)
                .stream().findFirst();
    }

    /** The facility's open registration row, locked until the surrounding transaction ends. */
    public Optional<OpenRegistration> lockOpenRegistration(String reference) {
        return jdbc.query(OPEN_REGISTRATION_SQL, new MapSqlParameterSource(P_REFERENCE, reference),
                (rs, i) -> new OpenRegistration(rs.getLong(COL_MAPPING_ID), rs.getString(COL_SIMPLEAPP_ID),
                        rs.getString(COL_REGISTRATION_STATUS))).stream().findFirst();
    }

    /** Puts the operator's SimpleApp facility id on the open row. Returns false when the row is no longer a CANDIDATE. */
    public boolean markRegistered(long mappingId, String simpleAppFacilityId, String actor, String reason) {
        return jdbc.update(MARK_REGISTERED_SQL, new MapSqlParameterSource().addValue(P_MAPPING_ID, mappingId)
                .addValue(P_SIMPLEAPP_ID, simpleAppFacilityId).addValue(P_ACTOR, actor).addValue(P_REASON, reason)) == 1;
    }

    /** A registered row for a facility that had no open one (created before the status existed, or a refused registration). */
    public long insertRegistered(String reference, String simpleAppFacilityId, String actor, String reason) {
        Long mappingId = jdbc.queryForObject(INSERT_REGISTERED_SQL, new MapSqlParameterSource().addValue(P_REFERENCE, reference)
                .addValue(P_SIMPLEAPP_ID, simpleAppFacilityId).addValue(P_ACTOR, actor).addValue(P_REASON, reason), Long.class);
        if (mappingId == null) {
            throw new IllegalStateException("The registration was not stored");
        }
        return mappingId;
    }

    /** Adds the facility's pending FAILURE row. Returns its mapping id, or empty when the facility already had one. */
    public Optional<Long> recordCreatedInUhis(String reference, String actor, String reason) {
        return jdbc.queryForList(RECORD_CREATED_SQL, new MapSqlParameterSource().addValue(P_REFERENCE, reference).addValue(P_ACTOR, actor)
                .addValue(P_REASON, reason), Long.class).stream().findFirst();
    }

    private static Row mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Row(rs.getLong(COL_MAPPING_ID), rs.getString(COL_SIMPLEAPP_ID), rs.getString("mapping_status"),
                rs.getString(COL_REGISTRATION_STATUS), rs.getString("registration_updated_by"), rs.getString("registration_reason"),
                text(rs.getTimestamp("registration_updated_at")), rs.getString("error_code"), rs.getString("error_message"));
    }

    private static String text(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().toString();
    }
}

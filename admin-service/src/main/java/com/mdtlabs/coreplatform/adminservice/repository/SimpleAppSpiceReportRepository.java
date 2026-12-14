package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;

/**
 * <p>
 * Read-only reports of the SPICE uploads (user-service database): a SPICE upload has no tables of its own, so a district's
 * result is its rows in the patient or facility identity map (source {@code SPICE_LINK}, its {@code partition_id}). This
 * repository only reads them.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Repository
public class SimpleAppSpiceReportRepository {

    /** Which upload: the identity map it fills (the patient or the facility map). */
    public enum Kind {
        PATIENT,
        FACILITY
    }

    private static final String P_PARTITION = "partition";
    private static final String P_STATUS = "status";
    private static final String P_ERROR_CODE = "errorCode";
    private static final String SPICE_ROWS = " WHERE partition_id = :" + P_PARTITION + " AND source = '"
            + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK + "' AND mapping_status <> 'SUPERSEDED'";
    private static final String FILTER = " AND (CAST(:" + P_STATUS + " AS varchar) IS NULL OR mapping_status = :" + P_STATUS + ")"
            + " AND (CAST(:" + P_ERROR_CODE + " AS varchar) IS NULL OR error_code = :" + P_ERROR_CODE + ")";

    // Every statement is a constant: the table and column names are fixed per Kind, and every value is a bound parameter.
    private static final String COUNTS_SELECT = "SELECT CASE WHEN mapping_status = 'INVALID' THEN 'INVALID:' || COALESCE(error_code, '')"
            + " ELSE mapping_status END AS status, count(*) AS n FROM ";
    private static final String COUNTS_GROUP = " GROUP BY 1 ORDER BY 1";
    private static final String PATIENT_COUNTS_SQL = COUNTS_SELECT + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE + SPICE_ROWS
            + COUNTS_GROUP;
    private static final String FACILITY_COUNTS_SQL = COUNTS_SELECT + SimpleAppSpiceLinkConstants.FACILITY_MAP_TABLE + SPICE_ROWS
            + COUNTS_GROUP;
    private static final String ROWS_SELECT = "SELECT mapping_id, spice_legacy_fhir_id, uhis_fhir_id, ";
    private static final String ROWS_COLUMNS = " AS simpleapp_id, mapping_status, error_code, error_message, updated_at FROM ";
    private static final String ROWS_PAGE = " ORDER BY mapping_id OFFSET :offset LIMIT :limit";
    private static final String PATIENT_ROWS_SQL = ROWS_SELECT + "simpleapp_patient_id" + ROWS_COLUMNS
            + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE + SPICE_ROWS + FILTER + ROWS_PAGE;
    private static final String FACILITY_ROWS_SQL = ROWS_SELECT + "simpleapp_facility_id" + ROWS_COLUMNS
            + SimpleAppSpiceLinkConstants.FACILITY_MAP_TABLE + SPICE_ROWS + FILTER + ROWS_PAGE;

    private static final String DISTRICT_NAME_SQL = "SELECT name FROM " + SimpleAppSpiceLinkConstants.DISTRICT_TABLE
            + " WHERE code = :code AND is_deleted = false ORDER BY id LIMIT 1";

    private final NamedParameterJdbcTemplate jdbc;

    public SimpleAppSpiceReportRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /** The name of the district whose code is {@code partitionId} (UHIS partitions are keyed by district code). */
    public Optional<String> districtNameOf(int partitionId) {
        return jdbc.queryForList(DISTRICT_NAME_SQL, new MapSqlParameterSource("code", String.valueOf(partitionId)), String.class)
                .stream().findFirst();
    }

    /** Rows per status; an INVALID row is counted under {@code INVALID:<error_code>}. */
    public Map<String, Long> statusCounts(Kind kind, int partitionId) {
        String sql = switch (kind) {
            case PATIENT -> PATIENT_COUNTS_SQL;
            case FACILITY -> FACILITY_COUNTS_SQL;
        };
        Map<String, Long> counts = new LinkedHashMap<>();
        RowCallbackHandler count = rs -> counts.put(rs.getString(P_STATUS), rs.getLong("n"));
        jdbc.query(sql, new MapSqlParameterSource(P_PARTITION, partitionId), count);
        return counts;
    }

    /** One page of the district's rows, oldest first, optionally of one status and / or error code. */
    public List<SimpleAppSpiceReportResponse.Row> rows(Kind kind, int partitionId, String status, String errorCode, int offset, int limit) {
        String sql = switch (kind) {
            case PATIENT -> PATIENT_ROWS_SQL;
            case FACILITY -> FACILITY_ROWS_SQL;
        };
        MapSqlParameterSource params = new MapSqlParameterSource(P_PARTITION, partitionId).addValue(P_STATUS, status)
                .addValue(P_ERROR_CODE, errorCode).addValue("offset", offset).addValue("limit", limit);
        return jdbc.query(sql, params, SimpleAppSpiceReportRepository::mapRow);
    }

    private static SimpleAppSpiceReportResponse.Row mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new SimpleAppSpiceReportResponse.Row(rs.getLong("mapping_id"), rs.getString("spice_legacy_fhir_id"),
                rs.getString("uhis_fhir_id"), rs.getString("simpleapp_id"), rs.getString("mapping_status"), rs.getString("error_code"),
                rs.getString("error_message"), text(rs.getTimestamp("updated_at")));
    }

    private static String text(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().toString();
    }
}

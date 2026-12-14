package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.Arrays;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;

/**
 * <p>
 * Read-only JDBC access to the UHIS facilities without an active SimpleApp facility mapping (user-service database), for the
 * export of the facilities still to be created in SimpleApp. The SPICE facility upload is matched and stored by
 * {@link SpiceFacilityLinkRepository}; its report is read by {@link SimpleAppSpiceReportRepository}.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
@Repository
public class SimpleAppSpiceFacilityRepository {

    public record UnmappedFacility(String uhisOrganizationId, long uhisHealthFacilityId, String facilityName, String facilityType,
            String facilityCode, String district, String districtCode, String upazila, String address, String city, String postalCode,
            String latitude, String longitude) {

        public List<String> values() {
            return Arrays.asList(uhisOrganizationId, String.valueOf(uhisHealthFacilityId), facilityName, facilityType,
                    facilityCode, district, districtCode, upazila, address, city, postalCode, latitude, longitude);
        }
    }

    private static final String UNMAPPED_SQL = "SELECT hf.fhir_id, hf.id, hf.name, hf.type, hf.code, d.name AS district,"
            + " d.code AS district_code, c.name AS upazila, hf.address, hf.city_name, hf.postal_code, hf.latitude, hf.longitude"
            + " FROM " + SimpleAppSpiceFacilityConstants.HEALTH_FACILITY_TABLE + " hf"
            + " JOIN " + SimpleAppSpiceFacilityConstants.DISTRICT_TABLE + " d ON d.id = hf.district_id"
            + " LEFT JOIN " + SimpleAppSpiceFacilityConstants.CHIEFDOM_TABLE + " c ON c.id = hf.chiefdom_id"
            + " WHERE hf.is_deleted = false AND hf.is_active = true AND hf.fhir_id IS NOT NULL AND btrim(hf.fhir_id) <> ''"
            + " AND (CAST(:code AS varchar) IS NULL OR d.code = CAST(:code AS varchar))"
            + " AND NOT EXISTS (SELECT 1 FROM " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE + " m"
            + " WHERE m.uhis_fhir_id = '" + SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX + "' || hf.fhir_id"
            + " AND m.mapping_status IN (" + SimpleAppSpiceFacilityConstants.ACTIVE_MAPPING_STATUSES + "))"
            + " ORDER BY d.name, hf.name, hf.id";

    private final NamedParameterJdbcTemplate jdbc;

    public SimpleAppSpiceFacilityRepository(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    public List<UnmappedFacility> unmappedFacilities(Integer partitionId) {
        MapSqlParameterSource params = new MapSqlParameterSource("code", partitionId == null ? null : String.valueOf(partitionId));
        return jdbc.query(UNMAPPED_SQL, params, (rs, i) -> new UnmappedFacility(rs.getString("fhir_id"), rs.getLong("id"),
                rs.getString("name"), rs.getString("type"), rs.getString("code"), rs.getString("district"), rs.getString("district_code"),
                rs.getString("upazila"), rs.getString("address"), rs.getString("city_name"), rs.getString("postal_code"),
                rs.getString("latitude"), rs.getString("longitude")));
    }
}

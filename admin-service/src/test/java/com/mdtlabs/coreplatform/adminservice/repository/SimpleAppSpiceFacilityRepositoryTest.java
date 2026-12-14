package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The SQL of the unmapped-facility export, with a fake JDBC data source (no database).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
class SimpleAppSpiceFacilityRepositoryTest {

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppSpiceFacilityRepository repository = new SimpleAppSpiceFacilityRepository(jdbc.dataSource());

    @Test
    void theExportListsActiveFacilitiesWithAnOrganization_withoutAnActiveMapping_forOneDistrict() {
        jdbc.returns(row("fhir_id", "861606", "id", 188L, "name", "Bhurungamari UHC", "type", "Upazila Health Complex", "code", "0137",
                "district", "KURIGRAM", "district_code", "49", "upazila", "BHURUNGAMARI", "address", "a, b", "city_name", null,
                "postal_code", null, "latitude", "75", "longitude", "77"));

        List<SimpleAppSpiceFacilityRepository.UnmappedFacility> facilities = repository.unmappedFacilities(49);

        assertThat(facilities).singleElement().satisfies(f -> assertThat(f.values()).containsExactly("861606", "188", "Bhurungamari UHC",
                "Upazila Health Complex", "0137", "KURIGRAM", "49", "BHURUNGAMARI", "a, b", null, null, "75", "77"));
        FakeJdbc.Call call = jdbc.last();
        assertThat(call.sql()).contains("hf.is_deleted = false AND hf.is_active = true AND hf.fhir_id IS NOT NULL")
                .contains("NOT EXISTS (SELECT 1 FROM " + SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE + " m")
                .contains("m.uhis_fhir_id = 'Organization/' || hf.fhir_id")
                .contains("m.mapping_status IN (" + SimpleAppSpiceFacilityConstants.ACTIVE_MAPPING_STATUSES + ")")
                .contains("(CAST(? AS varchar) IS NULL OR d.code = CAST(? AS varchar))");
        assertThat(call.values()).containsExactly("49", "49");
    }

    @Test
    void theExportWithoutADistrictCoversThemAll() {
        assertThat(repository.unmappedFacilities(null)).isEmpty();

        assertThat(jdbc.last().values()).containsExactly(null, null);
    }
}

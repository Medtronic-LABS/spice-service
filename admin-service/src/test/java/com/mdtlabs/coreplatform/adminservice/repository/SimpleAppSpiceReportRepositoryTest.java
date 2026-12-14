package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.Timestamp;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository.Kind;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The SQL of the SPICE upload reports: a district's rows in the patient / facility identity map (source SPICE_LINK) and its
 * last live upload on the district row, with a fake JDBC data source (no database).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
class SimpleAppSpiceReportRepositoryTest {

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppSpiceReportRepository repository = new SimpleAppSpiceReportRepository(jdbc.dataSource());

    @Test
    void theDistrictIsLookedUpByItsCode() {
        jdbc.returns(row("name", "KURIGRAM"));

        assertThat(repository.districtNameOf(49)).contains("KURIGRAM");
        assertThat(jdbc.last().values()).containsExactly("49");
        assertThat(repository.districtNameOf(12)).isEmpty();
    }

    @Test
    void invalidRowsAreCountedPerErrorCode_andSupersededRowsAreLeftOut() {
        jdbc.returns(row("status", "CANDIDATE", "n", 3L), row("status", "INVALID:NO_UHIS_PATIENT", "n", 2L));

        assertThat(repository.statusCounts(Kind.PATIENT, 49)).containsExactly(java.util.Map.entry("CANDIDATE", 3L),
                java.util.Map.entry("INVALID:NO_UHIS_PATIENT", 2L));
        assertThat(jdbc.last().sql()).contains("FROM " + SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE)
                .contains("source = '" + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK + "'")
                .contains("mapping_status <> 'SUPERSEDED'").contains("'INVALID:' || COALESCE(error_code, '')");
        assertThat(jdbc.last().values()).containsExactly(49);

        repository.statusCounts(Kind.FACILITY, 27);
        assertThat(jdbc.last().sql()).contains("FROM " + SimpleAppSpiceLinkConstants.FACILITY_MAP_TABLE)
                .doesNotContain(SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE);
        assertThat(jdbc.last().values()).containsExactly(27);
    }

    @Test
    void aPageOfRowsIsFiltered_andEachMapsItsOwnSimpleAppColumn() {
        Timestamp at = Timestamp.valueOf("2026-12-03 08:00:00");
        jdbc.returns(row("mapping_id", 5L, "spice_legacy_fhir_id", "271", "uhis_fhir_id", null, "simpleapp_id", null,
                "mapping_status", "INVALID", "error_code", "NO_MATCH", "error_message", "no facility named X", "updated_at", at));

        assertThat(repository.rows(Kind.FACILITY, 49, "INVALID", "NO_MATCH", 10, 5)).singleElement().satisfies(r -> {
            assertThat(r.mappingId()).isEqualTo(5L);
            assertThat(r.spiceId()).isEqualTo("271");
            assertThat(r.uhisFhirId()).isNull();
            assertThat(r.errorCode()).isEqualTo("NO_MATCH");
            assertThat(r.updatedAt()).isEqualTo(at.toInstant().toString());
        });
        FakeJdbc.Call call = jdbc.last();
        assertThat(call.sql()).contains("FROM " + SimpleAppSpiceLinkConstants.FACILITY_MAP_TABLE).contains("simpleapp_facility_id AS simpleapp_id")
                .contains("ORDER BY mapping_id OFFSET");
        assertThat(call.values()).containsExactly(49, "INVALID", "INVALID", "NO_MATCH", "NO_MATCH", 10, 5);

        repository.rows(Kind.PATIENT, 49, null, null, 0, 100);
        assertThat(jdbc.last().sql()).contains("simpleapp_patient_id AS simpleapp_id");
        assertThat(jdbc.last().values()).containsExactly(49, null, null, null, null, 0, 100);
    }
}

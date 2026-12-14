package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.Timestamp;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * <p>
 * The SQL of the SimpleApp facility registration repository, with a fake JDBC data source (no database).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
class SimpleAppFacilityRegistrationRepositoryTest {

    private static final String REF = "Organization/888341";

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppFacilityRegistrationRepository repository = new SimpleAppFacilityRegistrationRepository(jdbc.dataSource());

    @Test
    void theFacilityIsFoundByItsFhirId_withItsDistrictCode_deletedOnesExcluded() {
        jdbc.returns(row("id", 200L, "name", "Dinajpur", "district_code", "27"));

        assertThat(repository.findFacility("888341")).contains(new SimpleAppFacilityRegistrationRepository.Facility(200, "Dinajpur", "27"));

        assertThat(jdbc.last().sql()).contains("hf.fhir_id = ?").contains("hf.is_deleted = false")
                .contains("LEFT JOIN " + SimpleAppFacilityRegistrationConstants.DISTRICT_TABLE);
        assertThat(jdbc.last().values()).containsExactly("888341");
    }

    @Test
    void theCurrentRowsLeaveHistoryOut_andReadTheRegistrationColumns() {
        Timestamp at = Timestamp.valueOf("2026-12-01 10:55:42");
        jdbc.returns(row("mapping_id", 3L, "simpleapp_facility_id", null, "mapping_status", "CANDIDATE",
                "simpleapp_registration_status", "FAILURE", "registration_updated_by", "superuser", "registration_reason", "r",
                "registration_updated_at", at, "error_code", null, "error_message", null));

        assertThat(repository.currentRows(REF)).singleElement().satisfies(r -> {
            assertThat(r.mappingId()).isEqualTo(3);
            assertThat(r.registrationStatus()).isEqualTo("FAILURE");
            assertThat(r.registrationUpdatedAt()).isEqualTo(at.toInstant().toString());
        });
        assertThat(jdbc.last().sql()).contains("mapping_status <> 'SUPERSEDED'").contains("ORDER BY mapping_id");
    }

    @Test
    void aRowWithoutARegistrationTime_readsAsNull() {
        jdbc.returns(row("mapping_id", 1L, "simpleapp_facility_id", "927001", "mapping_status", "VALIDATED",
                "simpleapp_registration_status", null, "registration_updated_by", null, "registration_reason", null,
                "registration_updated_at", null, "error_code", null, "error_message", null));

        assertThat(repository.currentRows("Organization/867942")).singleElement()
                .satisfies(r -> assertThat(r.registrationUpdatedAt()).isNull());
    }

    @Test
    void theActiveOwnerOfASimpleAppFacilityIsLookedUpAmongActiveMappings() {
        jdbc.returns(row("uhis_fhir_id", "Organization/867942"));

        assertThat(repository.findActiveOwner("927001")).contains("Organization/867942");

        assertThat(jdbc.last().sql()).contains("simpleapp_facility_id = ?").contains("mapping_status IN ('VALIDATED', 'CORRECTED')");
    }

    @Test
    void theOpenRegistrationIsLocked() {
        jdbc.returns(row("mapping_id", 3L, "simpleapp_facility_id", null, "simpleapp_registration_status", "FAILURE"));

        assertThat(repository.lockOpenRegistration(REF))
                .contains(new SimpleAppFacilityRegistrationRepository.OpenRegistration(3, null, "FAILURE"));

        assertThat(jdbc.last().sql()).contains("mapping_status = 'CANDIDATE'").contains("simpleapp_registration_status IS NOT NULL")
                .endsWith("FOR UPDATE");
    }

    @Test
    void markingRegisteredOnlyTouchesACandidate_andReportsWhetherItDid() {
        jdbc.updates(1, 0);

        assertThat(repository.markRegistered(3, "927002", "superuser", "dashboard")).isTrue();
        assertThat(jdbc.last().sql()).contains("simpleapp_registration_status = '"
                + SimpleAppFacilityRegistrationConstants.STATUS_SUCCESS + "'").contains("mapping_status = 'CANDIDATE'");
        assertThat(jdbc.last().values()).contains("927002", "superuser", "dashboard", 3L);

        assertThat(repository.markRegistered(3, "927002", "superuser", "dashboard")).isFalse();
    }

    @Test
    void aRegisteredRowIsInsertedAsACandidate() {
        jdbc.returns(row("mapping_id", 9L));

        assertThat(repository.insertRegistered(REF, "927002", "superuser", "dashboard")).isEqualTo(9);

        assertThat(jdbc.last().sql()).startsWith("INSERT INTO " + SimpleAppFacilityRegistrationConstants.MAP_TABLE)
                .contains("'CANDIDATE', '" + SimpleAppFacilityRegistrationConstants.STATUS_SUCCESS + "'");
        assertThat(jdbc.last().values()).containsExactly(REF, "927002", "superuser", "dashboard");
    }

    @Test
    void aRegisteredRowThatWasNotStored_isAnError() {
        jdbc.returns(row("mapping_id", null));

        assertThatThrownBy(() -> repository.insertRegistered(REF, "927002", "superuser", "dashboard"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void thePendingRowIsAdded_andItsIdReturned_unlessTheFacilityIsMappedOrAlreadyOpen() {
        jdbc.returns(row("mapping_id", 5L));

        assertThat(repository.recordCreatedInUhis(REF, "superuser", "created")).contains(5L);

        assertThat(jdbc.last().sql()).startsWith("INSERT INTO " + SimpleAppFacilityRegistrationConstants.MAP_TABLE)
                .contains("'" + SimpleAppFacilityRegistrationConstants.STATUS_FAILURE + "'")
                .contains("WHERE NOT EXISTS").contains("ON CONFLICT DO NOTHING")
                .endsWith("RETURNING mapping_id").doesNotContain("_audit");

        assertThat(repository.recordCreatedInUhis(REF, "superuser", "created")).as("nothing added").isEmpty();
    }
}

package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppFacilityRegistrationConstantsTest {

    @Test
    void statusesTablesAndPermittedPathsMatchTheFlywayScript() throws Exception {
        String sql = SimpleAppMigrationScripts.read();

        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS " + SimpleAppFacilityRegistrationConstants.MAP_TABLE + " (")
                .contains("'" + SimpleAppFacilityRegistrationConstants.STATUS_FAILURE + "'")
                .contains("'" + SimpleAppFacilityRegistrationConstants.STATUS_SUCCESS + "'")
                .contains("'" + SimpleAppFacilityRegistrationConstants.BASE_PATH + SimpleAppFacilityRegistrationConstants.REGISTRATION_PATH + "'")
                .doesNotContain("FROM health_facility");
    }

    @Test
    void theFhirIdAndSimpleAppIdFormatsRefuseWhatCannotBeAReferenceOrAHeader() {
        assertThat(SimpleAppFacilityRegistrationConstants.FHIR_ID.matcher("888341").matches()).isTrue();
        assertThat(SimpleAppFacilityRegistrationConstants.FHIR_ID.matcher("Organization/888341").matches()).isFalse();
        assertThat(SimpleAppFacilityRegistrationConstants.FHIR_ID.matcher("a".repeat(65)).matches()).isFalse();
        assertThat(SimpleAppFacilityRegistrationConstants.SIMPLEAPP_FACILITY_ID.matcher("9d41fd93-1c2b").matches()).isTrue();
        assertThat(SimpleAppFacilityRegistrationConstants.SIMPLEAPP_FACILITY_ID.matcher("has space").matches()).isFalse();
    }

    @Test
    void onlyValidatedAndCorrectedAreActive() {
        assertThat(SimpleAppFacilityRegistrationConstants.ACTIVE_MAPPINGS).containsExactlyInAnyOrder("VALIDATED", "CORRECTED");
        assertThat(SimpleAppFacilityRegistrationConstants.ACTIVE_MAPPING_STATUSES).isEqualTo("'VALIDATED', 'CORRECTED'");
        assertThat(SimpleAppFacilityRegistrationConstants.REGISTER_FIELDS).containsExactlyInAnyOrder("simpleapp_facility_id", "reason");
    }
}

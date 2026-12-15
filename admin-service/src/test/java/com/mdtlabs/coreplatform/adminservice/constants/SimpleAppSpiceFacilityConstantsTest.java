package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppSpiceFacilityConstantsTest {

    @Test
    void tablesAndPermittedPathsMatchTheFlywayScripts() throws Exception {
        String sql = SimpleAppMigrationScripts.read();
        String base = SimpleAppSpiceFacilityConstants.BASE_PATH;

        assertThat(sql).contains(SimpleAppSpiceFacilityConstants.FACILITY_MAP_TABLE)
                .doesNotContain("spice_facility_loaded_at").doesNotContain("spice_facility_loaded_by")
                .contains("'" + base + SimpleAppSpiceFacilityConstants.UPLOAD_PATH + "'")
                .contains("'" + base + SimpleAppSpiceFacilityConstants.REPORT_PATH + "'")
                .doesNotContain("/approve").doesNotContain("spice_facility_approved_at")
                .contains("'" + base + SimpleAppSpiceFacilityConstants.EXPORT_PATH + "'")
                .doesNotContain("simple_app_facility_run").doesNotContain("simple_app_facility_row");
    }

    @Test
    void theRecordIsTheMigrationTeamsFourFields_withoutAUhisOrganizationId() {
        assertThat(SimpleAppSpiceFacilityConstants.RECORD_FIELDS).containsExactlyInAnyOrder("spice_site_id", "spice_site_name",
                "spice_organization_id", "simple_app_status");
    }

    @Test
    void theCsvStartsWithTheUhisOrganization() {
        assertThat(SimpleAppSpiceFacilityConstants.CSV_COLUMNS).startsWith("uhis_organization_id", "uhis_health_facility_id", "facility_name");
        assertThat(SimpleAppSpiceFacilityConstants.CSV_FORMULA_PREFIXES).contains('=', '+', '-', '@');
    }
}

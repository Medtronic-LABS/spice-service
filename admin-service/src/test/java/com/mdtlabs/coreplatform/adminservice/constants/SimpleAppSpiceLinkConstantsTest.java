package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppSpiceLinkConstantsTest {

    @Test
    void tablesColumnsAndPathsMatchTheFlywayScripts() throws Exception {
        String sql = SimpleAppMigrationScripts.read();
        String base = SimpleAppSpiceLinkConstants.BASE_PATH;

        assertThat(base).isEqualTo("/simpleapp-integration/spice-patients");

        assertThat(sql).doesNotContain("/spice-links").contains(SimpleAppSpiceLinkConstants.PATIENT_MAP_TABLE).contains(SimpleAppSpiceLinkConstants.FACILITY_MAP_TABLE)
                .contains(SimpleAppSpiceLinkConstants.INTEGRATION_DISTRICT_TABLE)
                .doesNotContain("spice_link_loaded_at").doesNotContain("spice_link_loaded_by")
                .contains("'" + SimpleAppSpiceLinkConstants.SOURCE_SPICE_LINK + "'")
                .contains("'" + SimpleAppSpiceLinkConstants.OUTCOME_INVALID + "'")
                .contains("'" + base + "'")
                .contains("'" + base + SimpleAppSpiceLinkConstants.REPORT_PATH + "'")
                .doesNotContain("/approve").doesNotContain("spice_link_approved_at")
                .doesNotContain("simple_app_spice_link_run").doesNotContain("simple_app_spice_link_row");
        SimpleAppSpiceLinkConstants.MAPPING_STATUSES.forEach(status -> assertThat(sql).contains("'" + status + "'"));
    }

    @Test
    void theBlockerTokenPattern_extractsEveryMarkerAsAWholeToken() {
        java.util.regex.Matcher tokens = java.util.regex.Pattern.compile(SimpleAppSpiceLinkConstants.BLOCKER_TOKEN_PATTERN)
                .matcher("MAPPING_MISSING: waiting for " + SimpleAppSpiceLinkConstants.blockerMarker("Patient/600") + " and "
                        + SimpleAppSpiceFacilityConstants.blockerMarker("Organization/888341") + " (partition:52)");
        java.util.List<String> found = new java.util.ArrayList<>();
        while (tokens.find()) {
            found.add(tokens.group());
        }

        assertThat(found).containsExactly("(Patient/600)", "(Organization/888341)", "(partition:52)");
    }

    @Test
    void oneUploadCarriesAtMost20000RecordsByDefault() {
        assertThat(SimpleAppSpiceLinkConstants.PROP_MAX_RECORDS).isEqualTo("${app.simpleapp-spice-link.max-records:20000}");
    }

    @Test
    void organizationLookupsUseTheirOwnSmallerBatch_patientLookupsKeep500() {
        assertThat(SimpleAppSpiceLinkConstants.PROP_ORGANIZATION_LOOKUP_REQUEST_SIZE)
                .isEqualTo("${app.simpleapp-spice-link.organization-lookup-request-size:100}");
        assertThat(SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE).isEqualTo(500);
        assertThat(SimpleAppSpiceLinkConstants.SPICE_LOOKUP_MAX_REQUEST_SIZE).isEqualTo(1000);
    }

    @Test
    void theOfflineSyncFallbackIsOffByDefault_andOnlyReadsTheMembersTheMigrationCreated() {
        assertThat(SimpleAppSpiceLinkConstants.PROP_MIGRATION_DEVICE_IDS).isEqualTo("${app.simpleapp-spice-link.migration-device-ids:}");
        assertThat(SimpleAppSpiceLinkConstants.OFFLINE_SYNC_TABLE).isEqualTo("offline_sync");
        assertThat(SimpleAppSpiceLinkConstants.OFFLINE_SYNC_ARCHIVE_TABLE).isEqualTo("offline_sync_archive");
        assertThat(SimpleAppSpiceLinkConstants.OFFLINE_SYNC_TYPE_MEMBER).isEqualTo("HouseholdMember");
        assertThat(SimpleAppSpiceLinkConstants.OFFLINE_SYNC_STATUS_SUCCESS).isEqualTo("Success");
    }

    @Test
    void theRecordIsTheMigrationTeamsFiveFields_andTheUploadHasNoRunFields() {
        assertThat(SimpleAppSpiceLinkConstants.RECORD_FIELDS).containsExactlyInAnyOrder("patient_id", "spice_legacy_fhir_id",
                "fhir_resource_type", "simple_app_status", "national_id");
        assertThat(SimpleAppSpiceLinkConstants.UPLOAD_FIELDS).containsExactlyInAnyOrder("partition_id", "dry_run", "records");
        assertThat(SimpleAppSpiceLinkConstants.DIGITS.matcher("752892").matches()).isTrue();
        assertThat(SimpleAppSpiceLinkConstants.DIGITS.matcher("75a").matches()).isFalse();
        assertThat(SimpleAppSpiceLinkConstants.ERROR_CODE.matcher("NO_UHIS_PATIENT").matches()).isTrue();
        assertThat(SimpleAppSpiceLinkConstants.ERROR_CODE.matcher("no match").matches()).isFalse();
    }
}

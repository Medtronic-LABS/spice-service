package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppOutboxConstantsTest {

    @Test
    void thePublicPathsAreTheOnesTheFlywayScriptPermits() throws Exception {
        String sql = SimpleAppMigrationScripts.readOutboxPermissions();

        assertThat(sql).contains("('GET',  '" + SimpleAppOutboxConstants.BASE_PATH + SimpleAppOutboxConstants.ROW_PATH + "')")
                .contains("('POST', '" + SimpleAppOutboxConstants.BASE_PATH + SimpleAppOutboxConstants.REPROCESS_PATH + "')")
                .contains("('POST', '" + SimpleAppOutboxConstants.BASE_PATH + SimpleAppOutboxConstants.CONFIRM_DELIVERED_PATH + "')")
                .contains("ARRAY['SUPER_ADMIN']");
    }

    @Test
    void theBulkPathIsTheOneTheFlywayScriptPermits() throws Exception {
        assertThat(SimpleAppMigrationScripts.readBulkReprocessPermission())
                .contains("('POST', '" + SimpleAppOutboxConstants.BASE_PATH + SimpleAppOutboxConstants.BULK_REPROCESS_PATH + "')")
                .contains("ARRAY['SUPER_ADMIN']");
    }

    @Test
    void theUpstreamApiIsSimpleAppServicesOutboxOperatorApi() {
        assertThat(SimpleAppOutboxConstants.UPSTREAM_ROW_PATH).isEqualTo("/integration/outbox/{outboxId}");
        assertThat(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH).isEqualTo("/integration/outbox/{outboxId}/reprocess");
        assertThat(SimpleAppOutboxConstants.UPSTREAM_CONFIRM_DELIVERED_PATH).isEqualTo("/integration/outbox/{outboxId}/confirm-delivered");
        assertThat(SimpleAppOutboxConstants.UPSTREAM_BULK_REPROCESS_PATH).isEqualTo("/integration/outbox/bulk-reprocess");
        assertThat(SimpleAppOutboxConstants.BULK_MAX_LIMIT).as("simple-app-service's page limit").isEqualTo(100);
        assertThat(SimpleAppOutboxConstants.HEADER_ACCESS_KEY_ID).isEqualTo("accessKeyId");
        assertThat(SimpleAppOutboxConstants.HEADER_SECRET_ACCESS_KEY).isEqualTo("secretAccessKey");
        assertThat(SimpleAppOutboxConstants.PROP_ACCESS_KEY_ID).isEqualTo("${app.simple-app-operator-access-key-id:}");
        assertThat(SimpleAppOutboxConstants.PROP_SECRET_ACCESS_KEY).isEqualTo("${app.simple-app-operator-secret-access-key:}");
    }

    @Test
    void everyReasonOfSimpleAppService_isARefusalCode_butSpringsErrorPhrasesAreNot() {
        java.util.List.of("INVALID_INPUT", "NOT_FOUND", "RESOURCE_UNAVAILABLE", "NOT_ELIGIBLE", "NOT_PARKED", "RISK_NOT_ACKNOWLEDGED",
                "PREREQUISITE_FAILED", "CONFLICT", "ACTOR_NOT_VERIFIED").forEach(reason -> assertThat(SimpleAppOutboxConstants.UPSTREAM_REASON.matcher(reason).matches())
                        .as(reason).isTrue());
        java.util.List.of("Not Found", "Bad Request", "Forbidden", "Unauthorized", "not_found", "_X")
                .forEach(phrase -> assertThat(SimpleAppOutboxConstants.UPSTREAM_REASON.matcher(phrase).matches()).as(phrase).isFalse());
        assertThat(SimpleAppOutboxConstants.UPSTREAM_REASON_NOT_FOUND).isEqualTo("NOT_FOUND");
    }

    @Test
    void eachRequestAcceptsOnlyItsOwnFields() {
        assertThat(SimpleAppOutboxConstants.REPROCESS_FIELDS).containsExactlyInAnyOrder("reason", "acknowledge_duplicate_risk");
        assertThat(SimpleAppOutboxConstants.CONFIRM_DELIVERED_FIELDS).containsExactlyInAnyOrder("reason", "delivered_version");
        assertThat(SimpleAppOutboxConstants.REPROCESS_FIELDS).doesNotContain("actor");
        assertThat(SimpleAppOutboxConstants.CONFIRM_DELIVERED_FIELDS).doesNotContain("actor");
        assertThat(SimpleAppOutboxConstants.BULK_REPROCESS_FIELDS).doesNotContain("actor")
                .contains("status", "reason", "error_prefix", "parked_from", "parked_to", "after_outbox_id", "limit");
        assertThat(SimpleAppOutboxConstants.BULK_STATUSES).containsExactlyInAnyOrder("FAILED", "BLOCKED", "UNCONFIRMED", "EXCLUDED");
    }
}

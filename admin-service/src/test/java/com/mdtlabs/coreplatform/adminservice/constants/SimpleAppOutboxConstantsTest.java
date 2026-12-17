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
    void theSyncStatusPathIsTheOneTheFlywayScriptPermits() throws Exception {
        assertThat(SimpleAppOutboxConstants.BASE_PATH + SimpleAppOutboxConstants.SYNC_STATUS_PATH)
                .isEqualTo("/simpleapp-integration/outbox/sync-status");
        assertThat(SimpleAppMigrationScripts.readSyncStatusPermission())
                .contains("('POST', '" + SimpleAppOutboxConstants.BASE_PATH + SimpleAppOutboxConstants.SYNC_STATUS_PATH + "')")
                .contains("ARRAY['SUPER_ADMIN']");
    }

    @Test
    void theSearchByDistrict_hasAnIndexInItsOrder() throws Exception {
        // SimpleAppOutboxStatusRepository: WHERE outbox_id > ? AND partition_id = ? ... ORDER BY outbox_id
        assertThat(SimpleAppMigrationScripts.readOutboxPartitionIndex())
                .contains("CREATE INDEX IF NOT EXISTS simple_app_integration_outbox_partition_idx")
                .contains("ON " + SimpleAppDistrictGateConstants.OUTBOX_TABLE + " (partition_id, outbox_id)")
                .doesNotContain("CONCURRENTLY IF");
    }

    @Test
    void theSearchByPatientAndCategory_usesColumnsTheFlywayScriptsAdd_andEveryCategoryTheyList() throws Exception {
        String scripts = SimpleAppMigrationScripts.readOutboxDetailColumns();
        assertThat(scripts).contains("ADD COLUMN IF NOT EXISTS " + SimpleAppOutboxConstants.FIELD_PARENT_PATIENT_ID + " ")
                .contains("ADD COLUMN IF NOT EXISTS " + SimpleAppOutboxConstants.FIELD_RESOURCE_CATEGORY + " ")
                .contains("ON " + SimpleAppDistrictGateConstants.OUTBOX_TABLE + " (parent_patient_id)");
        assertThat(SimpleAppOutboxConstants.CATEGORIES_BY_FILTER).hasSize(9);
        SimpleAppOutboxConstants.CATEGORIES_BY_FILTER.forEach((filter, stored) -> assertThat(stored).as(filter).contains(filter));
        SimpleAppOutboxConstants.CATEGORIES_BY_FILTER.keySet().stream().filter(category -> !category.contains(","))
                .forEach(category -> assertThat(scripts).as(category).contains(category));
    }

    @Test
    void theSyncStatusRequest_namesTheRecordByTypeAndId() {
        assertThat(SimpleAppOutboxConstants.SYNC_STATUS_FIELDS).containsExactlyInAnyOrder("resource_type", "resource_id", "partition_id",
                "parent_patient_id", "resource_category", "status", "limit", "after_outbox_id");
        assertThat(SimpleAppOutboxConstants.OUTBOX_STATUSES_BY_STATUS_FILTER).containsOnlyKeys("SENT", "SUCCESS", "REJECTED", "FAILED",
                "BLOCKED", "IN_PROGRESS", "PENDING", "PROCESSING", "UNCONFIRMED", "EXCLUDED");
        assertThat(SimpleAppOutboxConstants.OUTBOX_STATUSES_BY_STATUS_FILTER.get("IN_PROGRESS")).containsExactlyInAnyOrder("PENDING",
                "PROCESSING");
        // every summary status can be searched for, and selects exactly the outbox statuses that summarise to it
        SimpleAppOutboxConstants.SYNC_STATUS_BY_OUTBOX_STATUS.forEach((outbox, sync) ->
                assertThat(SimpleAppOutboxConstants.OUTBOX_STATUSES_BY_STATUS_FILTER.get(sync)).as(sync).contains(outbox));
        assertThat(SimpleAppOutboxConstants.SYNC_STATUS_DEFAULT_LIMIT).isBetween(1, SimpleAppOutboxConstants.SYNC_STATUS_MAX_LIMIT);
        assertThat(SimpleAppOutboxConstants.SYNC_STATUS_BY_OUTBOX_STATUS).containsOnlyKeys("SUCCESS", "FAILED", "BLOCKED", "PENDING",
                "PROCESSING", "UNCONFIRMED", "EXCLUDED");
        assertThat(SimpleAppOutboxConstants.SYNC_STATUS_BY_OUTBOX_STATUS.values()).doesNotContain(SimpleAppOutboxConstants.SYNC_UNKNOWN);
        java.util.List.of("Patient", "Observation", "Condition", "Appointment", "MedicationRequest", "Organization")
                .forEach(type -> assertThat(SimpleAppOutboxConstants.RESOURCE_TYPE.matcher(type).matches()).as(type).isTrue());
        java.util.List.of("patient", "Patient/1", "", "Pat ient")
                .forEach(type -> assertThat(SimpleAppOutboxConstants.RESOURCE_TYPE.matcher(type).matches()).as(type).isFalse());
        java.util.List.of("123", "100000000050", "a-b.C")
                .forEach(id -> assertThat(SimpleAppOutboxConstants.RESOURCE_ID.matcher(id).matches()).as(id).isTrue());
        java.util.List.of("Patient/1", "1/_history/2", "", "1".repeat(65), "1 2")
                .forEach(id -> assertThat(SimpleAppOutboxConstants.RESOURCE_ID.matcher(id).matches()).as(id).isFalse());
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

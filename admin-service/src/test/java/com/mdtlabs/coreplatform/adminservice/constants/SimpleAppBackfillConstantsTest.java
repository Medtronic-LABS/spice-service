package com.mdtlabs.coreplatform.adminservice.constants;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleAppBackfillConstantsTest {

    @Test
    void theRequestedStatusAndThePermittedPathsAreTheFlywayScripts() throws Exception {
        String sql = SimpleAppMigrationScripts.read();

        assertThat(sql).contains("'" + SimpleAppBackfillConstants.STATUS_REQUESTED + "'").contains("'" + SimpleAppBackfillConstants.STATUS_RUNNING + "'")
                .contains(SimpleAppBackfillConstants.RUN_TABLE).contains("max_batches")
                .contains("'" + SimpleAppBackfillConstants.BASE_PATH + "'")
                .contains("'" + SimpleAppBackfillConstants.BASE_PATH + SimpleAppBackfillConstants.RUN_PATH + "'");
    }

    @Test
    void oneActiveRunPerDistrict_isAPartialUniqueIndexOfTheFlywayScripts() throws Exception {
        String sql = SimpleAppMigrationScripts.readOneActiveRunIndex();

        assertThat(sql).contains("CREATE UNIQUE INDEX IF NOT EXISTS " + SimpleAppBackfillConstants.ONE_ACTIVE_RUN_INDEX)
                .contains("ON " + SimpleAppBackfillConstants.RUN_TABLE + " (partition_ids)")
                .contains("WHERE status IN ('" + SimpleAppBackfillConstants.STATUS_REQUESTED + "', '"
                        + SimpleAppBackfillConstants.STATUS_RUNNING + "');");
    }

    @Test
    void theTypesComeFromTheConfiguration_andPatientIsTheOnlyTypeWithoutACutoff() {
        assertThat(SimpleAppBackfillConstants.REQUEST_FIELDS).containsExactlyInAnyOrder("partition_id", "batch_size", "max_batches", "reason");
        assertThat(SimpleAppBackfillConstants.PROP_RESOURCE_TYPES).isEqualTo("${app.simpleapp-backfill.resource-types}");
        assertThat(SimpleAppBackfillConstants.RESOURCE_TYPES).contains("Patient", "Observation", "Condition", "Appointment", "MedicationRequest")
                .containsAll(SimpleAppBackfillConstants.TYPES_WITHOUT_CUTOFF);
        assertThat(SimpleAppBackfillConstants.DEFAULT_BATCH_SIZE).isBetween(SimpleAppBackfillConstants.MIN_BATCH_SIZE,
                SimpleAppBackfillConstants.MAX_BATCH_SIZE);
    }
}

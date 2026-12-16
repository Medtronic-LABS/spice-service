package com.mdtlabs.coreplatform.adminservice.constants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;

/**
 * <p>
 * user-service's SimpleApp integration Flyway scripts (the tables, admin-service's API permissions, the backfill index), read by
 * the constants tests to check table names, statuses and permitted paths against them. They are read from the user-service
 * checkout next to spice-service (the UHIS workspace). Without that checkout (a CI build of spice-service alone) those checks
 * are skipped; with it, a script that is missing (e.g. renamed) fails the test instead of skipping it silently.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
final class SimpleAppMigrationScripts {

    private static final Path MIGRATIONS = Path.of("../../user-service/user-service/src/main/resources/db/migration");
    static final Path TABLES = MIGRATIONS.resolve("V2026_12_08_002__CREATE_SIMPLEAPP_INTEGRATION_TABLES.sql");
    /** Every admin-service SimpleApp permission: operator APIs, the outbox API and its bulk reprocess. */
    static final Path PERMISSIONS = MIGRATIONS.resolve("V2026_12_08_003__ADD_SIMPLEAPP_INTEGRATION_API_PERMISSIONS.sql");
    static final Path ONE_ACTIVE_RUN_INDEX = MIGRATIONS.resolve("V2026_12_08_004__ADD_SIMPLEAPP_BACKFILL_ONE_ACTIVE_RUN_INDEX.sql");
    /** The outbox sync-status lookup's permission. */
    static final Path SYNC_STATUS_PERMISSION = MIGRATIONS.resolve("V2026_12_14_000__ADD_SIMPLEAPP_OUTBOX_SYNC_STATUS_API_PERMISSION.sql");
    /** The outbox index the sync-status search by district uses. */
    static final Path OUTBOX_PARTITION_INDEX = MIGRATIONS.resolve("V2026_12_14_001__ADD_SIMPLEAPP_OUTBOX_PARTITION_INDEX.sql");

    /** The outbox columns the sync-status search filters and answers by: the record's patient and its category. */
    static final Path OUTBOX_PARENT_PATIENT = MIGRATIONS.resolve("V2026_12_16_000__ADD_PARENT_PATIENT_ID_TO_SIMPLEAPP_OUTBOX.sql");
    static final Path OUTBOX_RESOURCE_CATEGORY = MIGRATIONS.resolve("V2026_12_16_001__ADD_RESOURCE_CATEGORY_TO_SIMPLEAPP_OUTBOX.sql");

    private SimpleAppMigrationScripts() {
    }

    /** The tables and the permissions, in Flyway order. */
    static String read() throws IOException {
        return readScript(TABLES) + "\n" + readScript(PERMISSIONS);
    }

    /** The outbox operator API's permissions (UHIS-3105), part of the permissions script. */
    static String readOutboxPermissions() throws IOException {
        return readScript(PERMISSIONS);
    }

    /** The outbox bulk reprocess permission, part of the permissions script. */
    static String readBulkReprocessPermission() throws IOException {
        return readScript(PERMISSIONS);
    }

    /** The outbox sync-status permission. */
    static String readSyncStatusPermission() throws IOException {
        return readScript(SYNC_STATUS_PERMISSION);
    }

    /** The outbox (partition_id, outbox_id) index. */
    static String readOutboxPartitionIndex() throws IOException {
        return readScript(OUTBOX_PARTITION_INDEX);
    }

    /** The outbox's parent_patient_id and resource_category columns. */
    static String readOutboxDetailColumns() throws IOException {
        return readScript(OUTBOX_PARENT_PATIENT) + "\n" + readScript(OUTBOX_RESOURCE_CATEGORY);
    }

    /** The backfill's one-active-run-per-district index. */
    static String readOneActiveRunIndex() throws IOException {
        return readScript(ONE_ACTIVE_RUN_INDEX);
    }

    /** Skipped without a user-service checkout; a missing script in an existing checkout fails. */
    private static String readScript(Path script) throws IOException {
        Assumptions.assumeTrue(Files.isDirectory(MIGRATIONS),
                "user-service is not checked out next to spice-service: Flyway script check skipped");
        Assertions.assertTrue(Files.exists(script), "user-service has no " + script.getFileName()
                + ": the migration was renamed or removed; point SimpleAppMigrationScripts at the current one");
        return Files.readString(script);
    }
}

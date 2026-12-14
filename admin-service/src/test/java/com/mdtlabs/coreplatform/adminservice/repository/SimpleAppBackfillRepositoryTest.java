package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppBackfillConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The SQL of the district backfill repository and how runs are read, with a fake JDBC data source (no database).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
class SimpleAppBackfillRepositoryTest {

    private static final Timestamp AT = Timestamp.valueOf("2026-11-30 10:00:00");

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppBackfillRepository repository = new SimpleAppBackfillRepository(jdbc.dataSource());

    private static Map<String, Object> runRow(String status, String partitions) {
        return row("run_id", 12L, "status", status, "resource_types", "Condition,Patient", "partition_ids", partitions, "batch_size", 500,
                "max_batches", 0, "actor", "superuser", "reason", "go-live", "scanned", 10L, "created_rows", 5L, "advanced_rows", 0L,
                "unchanged_rows", 0L, "skipped_deleted", 0L, "skipped_invalid", 0L, "held_by_district", 5L, "mapping_unresolved", 0L,
                "skipped_baseline", 5L, "skipped_no_cutoff", 0L, "batches", 1L, "last_error", null, "started_at", AT, "updated_at", AT,
                "finished_at", null);
    }

    @Test
    void aRequestIsStoredRequested_withTheScopeAsFhirServerWritesIt() {
        jdbc.returns(runRow("REQUESTED", "27"));

        SimpleAppBackfillRunResponse run = repository.insertRequested(27, List.of("Patient", "Condition"), 500, 0, "superuser", "go-live");

        assertThat(run.status()).isEqualTo("REQUESTED");
        assertThat(run.partitionId()).isEqualTo(27);
        assertThat(run.resourceTypes()).containsExactly("Condition", "Patient");
        assertThat(run.startedAt()).isEqualTo(AT.toInstant().toString());
        assertThat(jdbc.last().sql()).startsWith("INSERT INTO " + SimpleAppBackfillConstants.RUN_TABLE)
                .contains("VALUES ('" + SimpleAppBackfillConstants.STATUS_REQUESTED + "'");
        assertThat(jdbc.last().values()).containsExactly("Condition,Patient", "27", 500, 0, "superuser", "go-live");
    }

    @Test
    void theActiveRunOfADistrictIsARequestedOrRunningOne() {
        jdbc.returns(runRow("RUNNING", "27"));

        assertThat(repository.activeRun(27)).hasValueSatisfying(run -> assertThat(run.status()).isEqualTo("RUNNING"));
        assertThat(jdbc.last().sql()).contains("status IN ('REQUESTED', 'RUNNING')");
        assertThat(jdbc.last().values()).containsExactly("27");
        assertThat(repository.activeRun(28)).isEmpty();
    }

    @Test
    void aRunIsFound_andRecentRunsAreListedPerDistrictOrForAll() {
        jdbc.returns(runRow("COMPLETED", "27"));
        assertThat(repository.find(12)).isPresent();

        jdbc.returns(runRow("COMPLETED", "41,47"));
        assertThat(repository.recent(null, 5)).singleElement().satisfies(run -> assertThat(run.partitionId()).isNull());
        assertThat(jdbc.last().values()).containsExactly(null, null, 5);

        repository.recent(27, 5);
        assertThat(jdbc.last().values()).containsExactly("27", "27", 5);
    }

    @Test
    void theDistrictAndItsCutoffAreLookedUp() {
        jdbc.returns(row("name", "DINAJPUR"));
        assertThat(repository.districtNameOf(27)).contains("DINAJPUR");

        jdbc.returns(row("exists", true));
        assertThat(repository.hasCutoff(27)).isTrue();
        assertThat(jdbc.last().sql()).contains(SimpleAppBackfillConstants.DISTRICT_STATE_TABLE).contains("migration_cutoff IS NOT NULL");
        jdbc.returns(row("exists", false));
        assertThat(repository.hasCutoff(28)).isFalse();
    }
}

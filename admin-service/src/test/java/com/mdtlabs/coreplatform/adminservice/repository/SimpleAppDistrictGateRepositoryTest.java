package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.Timestamp;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The SQL of the district gate repository and how gates are read, with a fake JDBC data source (no database).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
class SimpleAppDistrictGateRepositoryTest {

    private static final Timestamp AT = Timestamp.valueOf("2026-11-29 15:16:46");
    private static final Timestamp CUTOFF = Timestamp.from(java.time.Instant.parse("2026-11-28T10:00:00Z"));

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppDistrictGateRepository repository = new SimpleAppDistrictGateRepository(jdbc.dataSource());

    private static java.util.Map<String, Object> gate(String mode) {
        return row("partition_id", 49, "district_code", "KURIGRAM", "mode", mode, "updated_by", "superuser", "reason", "r", "updated_at", AT);
    }

    @Test
    void aGateIsLockedForAChange_andReadWithItsTime() {
        jdbc.returns(gate("HOLD"));

        assertThat(repository.findForUpdate(49)).contains(
                new SimpleAppDistrictGateRepository.Gate(49, "KURIGRAM", "HOLD", "superuser", "r", AT.toInstant()));
        assertThat(jdbc.last().sql()).startsWith("SELECT partition_id, district_code, mode, mode_updated_by AS updated_by")
                .contains("FROM " + SimpleAppDistrictGateConstants.GATE_TABLE).endsWith("FOR UPDATE");
        assertThat(jdbc.last().values()).containsExactly(49);
        assertThat(repository.findForUpdate(50)).isEmpty();
    }

    @Test
    void aDistrictWithOnlyACutoffHasNoGate_butItsRowIsLockedAndReadWithTheCutoff() {
        jdbc.returns(row("partition_id", 27, "district_code", "DINAJPUR", "mode", null, "updated_by", null, "reason", null, "updated_at", null,
                "migration_cutoff", CUTOFF, "cutoff_updated_by", "superuser", "cutoff_reason", "export", "cutoff_updated_at", AT));

        assertThat(repository.findForUpdate(27)).contains(new SimpleAppDistrictGateRepository.Gate(27, "DINAJPUR", null, null, null, null,
                CUTOFF.toInstant(), "superuser", "export", AT.toInstant()));
        assertThat(jdbc.last().sql()).contains("migration_cutoff, cutoff_updated_by, cutoff_reason, cutoff_updated_at")
                .endsWith("FOR UPDATE").doesNotContain("mode IS NOT NULL");
    }

    @Test
    void aCutoffIsUpsertedWithoutTouchingTheGate_andReleasesTheRowsHeldForIt() {
        jdbc.returns(row("partition_id", 27, "district_code", "DINAJPUR", "mode", "HOLD", "migration_cutoff", CUTOFF));

        assertThat(repository.upsertCutoff(27, "DINAJPUR", CUTOFF.toInstant(), "superuser", "export").migrationCutoff())
                .isEqualTo(CUTOFF.toInstant());
        assertThat(jdbc.last().sql()).startsWith("INSERT INTO " + SimpleAppDistrictGateConstants.GATE_TABLE)
                .contains("migration_cutoff = EXCLUDED.migration_cutoff").contains("cutoff_updated_at = now()")
                .doesNotContain("mode =").contains("RETURNING");
        assertThat(jdbc.last().values()).containsExactly(27, "DINAJPUR", CUTOFF.toInstant().atOffset(ZoneOffset.UTC), "superuser", "export");


        jdbc.updates(3);
        assertThat(repository.releaseCutoffHeld(27)).isEqualTo(3);
        assertThat(jdbc.last().sql()).contains("SET status = 'PENDING'").contains("WHERE status = 'BLOCKED'");
        assertThat(jdbc.last().values()).containsExactly("(cutoff:27)");
    }

    @Test
    void allGatesAreListedInPartitionOrder() {
        jdbc.returns(gate("LIVE"), row("partition_id", 52, "district_code", null, "mode", "HOLD", "updated_by", "x", "reason", null,
                "updated_at", null));

        assertThat(repository.findAll()).extracting(SimpleAppDistrictGateRepository.Gate::partitionId).containsExactly(49, 52);
        assertThat(repository.findAll()).isEmpty();
        assertThat(jdbc.call(0).sql()).endsWith(SimpleAppDistrictGateConstants.GATE_TABLE + " ORDER BY partition_id");
    }

    @Test
    void anUpsertKeepsAnExistingLabelWhenNoneIsGiven() {
        jdbc.returns(gate("LIVE"));

        assertThat(repository.upsert(49, null, "LIVE", "superuser", "go live").mode()).isEqualTo("LIVE");
        assertThat(jdbc.last().sql()).contains("ON CONFLICT (partition_id) DO UPDATE SET district_code = COALESCE(EXCLUDED.district_code, "
                + SimpleAppDistrictGateConstants.GATE_TABLE + ".district_code)").contains("mode_reason = EXCLUDED.mode_reason")
                .doesNotContain("migration_cutoff =").contains("RETURNING");
        assertThat(jdbc.last().values()).containsExactly(49, null, "LIVE", "superuser", "go live");
    }

    @Test
    void aCreationWritesNothingWhenTheDistrictHasAGate_butFillsARowThatHasOnlyACutoff() {
        assertThat(repository.insertIfAbsent(49, "KURIGRAM", "HOLD", "superuser", "prepare")).isEmpty();
        assertThat(jdbc.last().sql()).contains("ON CONFLICT (partition_id) DO UPDATE SET")
                .contains("WHERE " + SimpleAppDistrictGateConstants.GATE_TABLE + ".mode IS NULL RETURNING");

        jdbc.returns(gate("HOLD"));
        assertThat(repository.insertIfAbsent(49, "KURIGRAM", "HOLD", "superuser", "prepare")).isPresent();
    }

    @Test
    void parkedRowsAreReleasedByTheDistrictMarker() {
        jdbc.updates(10);
        assertThat(repository.releaseParked(49)).isEqualTo(10);
        assertThat(jdbc.last().sql()).contains("SET status = 'PENDING'").contains("WHERE status = 'BLOCKED'");
        assertThat(jdbc.last().values()).containsExactly(SimpleAppDistrictGateConstants.marker(49));
    }

    @Test
    void theDistrictNameIsLookedUpByItsCode() {
        jdbc.returns(row("name", "KURIGRAM"));

        assertThat(repository.districtNameOf(49)).contains("KURIGRAM");
        assertThat(jdbc.last().values()).containsExactly("49");
        assertThat(repository.districtNameOf(99)).isEmpty();
    }
}

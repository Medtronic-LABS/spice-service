package com.mdtlabs.coreplatform.adminservice.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The read-only outbox search of the sync-status API, with a fake JDBC data source (no database).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 14, 2026
 */
class SimpleAppOutboxStatusRepositoryTest {

    private static final Instant AT = Instant.parse("2026-12-14T09:10:00Z");
    private static final Instant UPDATED = Instant.parse("2026-12-14T09:10:02Z");
    private static final String SELECT = "SELECT outbox_id, resource_type, resource_id, resource_version, dispatched_version, status";

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppOutboxStatusRepository repository = new SimpleAppOutboxStatusRepository(jdbc.dataSource());

    @Test
    void everyFilter_isABoundCondition_andTheRowIsReadAsStored() {
        jdbc.returns(row("outbox_id", 41L, "resource_type", "Patient", "resource_id", "123", "resource_version", 3L,
                "dispatched_version", 2L, "status", "UNCONFIRMED", "retry_count", 1, "next_retry_at", Timestamp.from(AT),
                "last_error", "UNCONFIRMED_OUTCOME: TIMEOUT", "partition_id", 27, "created_at", Timestamp.from(AT),
                "updated_at", Timestamp.from(UPDATED), "parent_patient_id", "123", "resource_category", "PATIENT"));

        assertThat(repository.find(new SimpleAppOutboxStatusRepository.Filter("Patient", "123", 27, "123",
                Set.of("PATIENT"), Set.of("UNCONFIRMED"), 40, 51)))
                .containsExactly(new SimpleAppOutboxStatusRepository.OutboxRow(41, "Patient", "123", 3, 2L, "UNCONFIRMED", 1, AT,
                        "UNCONFIRMED_OUTCOME: TIMEOUT", 27, AT, UPDATED, "123", "PATIENT"));
        assertThat(jdbc.last().sql()).startsWith(SELECT).contains("FROM " + SimpleAppDistrictGateConstants.OUTBOX_TABLE)
                .endsWith("WHERE outbox_id > ? AND resource_type = ? AND resource_id = ? AND partition_id = ?"
                        + " AND parent_patient_id = ? AND resource_category IN (?) AND status IN (?) ORDER BY outbox_id LIMIT ?")
                .doesNotContain("UPDATE");
        assertThat(jdbc.last().values()).containsExactly(40L, "Patient", "123", 27, "123", "PATIENT", "UNCONFIRMED", 51);
    }

    @Test
    void noFilter_selectsEveryRow_aPageAtATime() {
        repository.find(new SimpleAppOutboxStatusRepository.Filter(null, null, null, null, Set.of(), Set.of(), 0, 51));

        assertThat(jdbc.last().sql()).startsWith(SELECT).endsWith("WHERE outbox_id > ? ORDER BY outbox_id LIMIT ?")
                .doesNotContain("resource_type =").doesNotContain("status IN");
        assertThat(jdbc.last().values()).containsExactly(0L, 51);
    }

    @Test
    void aStatusFilterOfSeveralOutboxStatuses_selectsAnyOfThem() {
        repository.find(new SimpleAppOutboxStatusRepository.Filter(null, null, 49, null, Set.of(),
                Set.of("PENDING", "PROCESSING"), 0, 11));

        assertThat(jdbc.last().sql()).endsWith("WHERE outbox_id > ? AND partition_id = ? AND status IN (?, ?) ORDER BY outbox_id LIMIT ?");
        assertThat(jdbc.last().values()).contains("PENDING", "PROCESSING", 49);
    }

    @Test
    void everyRecordOfOnePatient_ofOneDiagnosis() {
        repository.find(new SimpleAppOutboxStatusRepository.Filter(null, null, null, "888577",
                Set.of("HYPERTENSION", "HYPERTENSION,DIABETES"), Set.of(), 0, 51));

        assertThat(jdbc.last().sql()).endsWith(
                "WHERE outbox_id > ? AND parent_patient_id = ? AND resource_category IN (?, ?) ORDER BY outbox_id LIMIT ?");
        assertThat(jdbc.last().values()).contains("888577", "HYPERTENSION", "HYPERTENSION,DIABETES");
    }

    @Test
    void nullableColumnsStayNull() {
        jdbc.returns(row("outbox_id", 42L, "resource_type", "Condition", "resource_id", "7", "resource_version", 1L,
                "dispatched_version", null, "status", "BLOCKED", "retry_count", 0, "next_retry_at", Timestamp.from(AT),
                "last_error", null, "partition_id", null, "created_at", Timestamp.from(AT), "updated_at", null,
                "parent_patient_id", null, "resource_category", null));

        SimpleAppOutboxStatusRepository.OutboxRow found = repository.find(
                new SimpleAppOutboxStatusRepository.Filter("Condition", "7", null, null, Set.of(), Set.of(), 0, 2)).get(0);

        assertThat(found.dispatchedVersion()).isNull();
        assertThat(found.partitionId()).isNull();
        assertThat(found.lastError()).isNull();
        assertThat(found.updatedAt()).isNull();
        assertThat(found.parentPatientId()).isNull();
        assertThat(found.resourceCategory()).isNull();
    }

    @Test
    void nothingMatching_isAnEmptyPage() {
        assertThat(repository.find(new SimpleAppOutboxStatusRepository.Filter("Patient", "999", 27, null, Set.of(), Set.of(), 0, 51))).isEmpty();
    }
}

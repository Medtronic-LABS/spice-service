package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;


import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p>
 * The SQL of a SPICE patient upload: the open identity-map row, validation, the district load and the outbox re-queue.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
class SimpleAppSpiceLinkRepositoryTest {

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SimpleAppSpiceLinkRepository repository = new SimpleAppSpiceLinkRepository(jdbc.dataSource(), manager());

    @Test
    void aLineIsInsertedOrUpdatesTheOpenRow_withTheSpiceSourceAndPartition() {
        jdbc.returns(row("mapping_id", 5L));

        assertThat(repository.saveLine(49, "752892", "Patient/600", "752892", "CANDIDATE", null, null)).isEqualTo(5L);

        assertThat(jdbc.last().sql()).startsWith("INSERT INTO simple_app_patient_identity_map")
                .contains("source, partition_id").contains("'SPICE_LINK'")
                .contains("ON CONFLICT (partition_id, spice_legacy_fhir_id)")
                .contains("mapping_status IN ('CANDIDATE', 'INVALID')").endsWith("RETURNING mapping_id");
        assertThat(jdbc.last().values()).containsExactly("Patient/600", "752892", "752892", "CANDIDATE", null, null, 49);
    }

    @Test
    void onlyTheOpenRowIsSuperseded() {
        assertThat(repository.supersedeOpen(49, "752892")).isEqualTo(1);
        assertThat(jdbc.last().sql()).contains("mapping_status = 'SUPERSEDED'").contains("mapping_status IN ('CANDIDATE', 'INVALID')");
    }

    @Test
    void oneActiveMappingIsReturned_andTwoAreNot() {
        jdbc.returns(row("uhis_fhir_id", "Patient/600", "simpleapp_patient_id", "752892"));
        assertThat(repository.activeByPatient("Patient/600")).contains(new SimpleAppSpiceLinkRepository.ActiveLink("Patient/600", "752892"));

        jdbc.returns(row("uhis_fhir_id", "Patient/600", "simpleapp_patient_id", "1"),
                row("uhis_fhir_id", "Patient/600", "simpleapp_patient_id", "2"));
        assertThat(repository.activeByPatient("Patient/600")).isEmpty();
    }

    @Test
    void activeMappingsOfManyPatients_areReadInBatches_andAPatientWithSeveralIsAbsent() {
        jdbc.returns(row("uhis_fhir_id", "Patient/600", "simpleapp_patient_id", "752892"),
                row("uhis_fhir_id", "Patient/601", "simpleapp_patient_id", "1"))
                .returns(row("uhis_fhir_id", "Patient/601", "simpleapp_patient_id", "2"));

        Map<String, SimpleAppSpiceLinkRepository.ActiveLink> active = repository.activeByPatients(
                List.of("Patient/600", "Patient/601", "Patient/602"), 2);

        assertThat(active).containsOnly(Map.entry("Patient/600", new SimpleAppSpiceLinkRepository.ActiveLink("Patient/600", "752892")));
        assertThat(jdbc.calls()).hasSize(2);
        assertThat(jdbc.call(0).sql()).contains("uhis_fhir_id IN (?, ?)").contains("mapping_status IN ('VALIDATED', 'CORRECTED')");
        assertThat(jdbc.call(1).values()).containsExactly("Patient/602");
    }

    @Test
    void anIdIsOwnedAsLegacyId_orElseAsSimpleAppId_andTheSecondQueryOnlyAsksForTheRest() {
        jdbc.returns(row("spice_legacy_fhir_id", "752892", "uhis_fhir_id", "Patient/1", "simpleapp_patient_id", "752892"))
                .returns(row("uhis_fhir_id", "Patient/2", "simpleapp_patient_id", "752893"));

        Map<String, SimpleAppSpiceLinkRepository.ActiveLink> owners = repository.activeByLegacyOrSimpleApp(
                List.of("752892", "752893", "752894"), 10);

        assertThat(owners).containsOnlyKeys("752892", "752893");
        assertThat(owners.get("752893").uhisFhirId()).isEqualTo("Patient/2");
        assertThat(jdbc.call(0).sql()).contains("spice_legacy_fhir_id IN (?, ?, ?)");
        assertThat(jdbc.call(1).sql()).contains("simpleapp_patient_id IN (?, ?)");
        assertThat(jdbc.call(1).values()).containsExactly("752893", "752894");
    }

    @Test
    void noIds_noQuery() {
        assertThat(repository.activeByPatients(List.of(), 10)).isEmpty();
        assertThat(repository.activeByLegacyOrSimpleApp(List.of(), 10)).isEmpty();
        assertThat(jdbc.calls()).isEmpty();
    }

    @Test
    void validatingACandidate_setsValidated_withoutTouchingTheOutbox() {
        jdbc.returns(row("mapping_id", 5L, "uhis_fhir_id", "Patient/600", "spice_legacy_fhir_id", "752892", "simpleapp_patient_id", "752892",
                "mapping_status", "CANDIDATE", "error_code", null));

        repository.validate(5L);

        assertThat(jdbc.call(0).sql()).contains("FOR UPDATE");
        assertThat(jdbc.calls().stream().map(FakeJdbc.Call::sql).toList()).anyMatch(sql -> sql.contains("mapping_status = 'VALIDATED'"))
                .noneMatch(sql -> sql.contains("simple_app_integration_outbox"));
    }

    @Test
    void parkedRowsAreReleasedByOneStatementPerChunk_matchingWholeBlockerTokens() {
        jdbc.updates(2);
        jdbc.updates(1);

        assertThat(repository.requeueParkedOn(List.of("Patient/600", "Patient/601", "Patient/602"), 2)).isEqualTo(3);

        assertThat(jdbc.calls()).hasSize(2);
        assertThat(jdbc.call(0).sql()).startsWith("UPDATE simple_app_integration_outbox").contains("regexp_matches(b.last_error")
                .contains("status = 'BLOCKED'").contains("status = 'PENDING'").doesNotContain("position(");
        assertThat(jdbc.call(0).values()).containsExactly("(Patient/600)", "(Patient/601)");
        assertThat(jdbc.call(1).values()).containsExactly("(Patient/602)");
    }

    @Test
    void noPatients_noRelease() {
        assertThat(repository.requeueParkedOn(List.of(), 10)).isZero();
        assertThat(jdbc.calls()).isEmpty();
    }

    @Test
    void pushFailedPatientsAreTheDistrictsInvalidRows() {
        jdbc.returns(row("uhis_fhir_id", "Patient/600"));

        assertThat(repository.pushFailedPatientsOf(49)).containsExactly("Patient/600");
        assertThat(jdbc.last().sql()).contains("error_code = 'SPICE_PUSH_FAILED'").contains("partition_id = ?");
    }

    private static PlatformTransactionManager manager() {
        PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        return manager;
    }
}

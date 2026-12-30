package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc.row;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The SQL that reads the migration's offline-sync records: both tables in one statement, only successful member records that are
 * not deleted, and never without the migration devices.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
class SpiceOfflineSyncRepositoryTest {

    private static final String DEVICE = "migration-device";
    private static final String MEMBER_FILTER = "WHERE type = ? AND reference_id IN (?, ?) AND is_deleted = false AND status = ?";

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SpiceOfflineSyncRepository repository = new SpiceOfflineSyncRepository(jdbc.dataSource());

    @Test
    void bothTablesAreReadInOneStatement_withEveryFilterOnEach() {
        repository.membersOf(List.of("43846", "43847"), Set.of(DEVICE), 10);

        assertThat(jdbc.calls()).hasSize(1);
        assertThat(jdbc.last().sql()).isEqualTo("SELECT reference_id, fhir_id FROM offline_sync " + MEMBER_FILTER + " AND device_id IN (?)"
                + " UNION SELECT reference_id, fhir_id FROM offline_sync_archive " + MEMBER_FILTER + " AND device_id IN (?)");
        assertThat(jdbc.last().values()).containsExactly("HouseholdMember", "43846", "43847", "Success", DEVICE,
                "HouseholdMember", "43846", "43847", "Success", DEVICE);
    }

    @Test
    void everyDistinctMemberIsKept_aRepeatedOneOnce_andAMissingFhirIdIsToldApartFromNoRecord() {
        jdbc.returns(row("reference_id", "1", "fhir_id", "501"), row("reference_id", "1", "fhir_id", " 501 "),
                row("reference_id", "2", "fhir_id", "502"), row("reference_id", "2", "fhir_id", "503"),
                row("reference_id", "3", "fhir_id", null), row("reference_id", "4", "fhir_id", " "),
                row("reference_id", "5", "fhir_id", null), row("reference_id", "5", "fhir_id", "505"));

        Map<String, Set<String>> members = repository.membersOf(List.of("1", "2", "3", "4", "5", "6"), Set.of(DEVICE), 10);

        assertThat(members).containsOnly(Map.entry("1", Set.of("501")), Map.entry("2", Set.of("502", "503")), Map.entry("3", Set.of()),
                Map.entry("4", Set.of()), Map.entry("5", Set.of("505")));
    }

    @Test
    void withoutAMigrationDevice_nothingIsRead() {
        assertThat(repository.membersOf(List.of("1"), Set.of(), 10)).isEmpty();
        assertThat(repository.idsFromOtherDevices(List.of("1"), Set.of(), 10)).isEmpty();
        assertThat(jdbc.calls()).isEmpty();
    }

    @Test
    void manyIdsAreReadInChunks() {
        jdbc.returns(row("reference_id", "1", "fhir_id", "501")).returns(row("reference_id", "3", "fhir_id", "503"));

        assertThat(repository.membersOf(List.of("1", "2", "3"), Set.of(DEVICE), 2)).containsOnlyKeys("1", "3");
        assertThat(jdbc.calls()).hasSize(2);
        assertThat(repository.membersOf(List.of(), Set.of(DEVICE), 2)).isEmpty();
        assertThat(jdbc.calls()).hasSize(2);
    }

    @Test
    void otherDevicesAreOnlyNamedByTheId_theirMembersAreNeverRead() {
        jdbc.returns(row("reference_id", "43846"));

        assertThat(repository.idsFromOtherDevices(List.of("43846", "43847"), Set.of(DEVICE), 10)).containsExactly("43846");

        assertThat(jdbc.last().sql()).doesNotContain("fhir_id").contains("offline_sync ", " UNION ", "offline_sync_archive ")
                .contains("(device_id IS NULL OR device_id NOT IN (?))");
    }
}

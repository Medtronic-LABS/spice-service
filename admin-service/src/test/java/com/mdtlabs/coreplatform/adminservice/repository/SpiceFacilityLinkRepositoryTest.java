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

/** The SQL of a SPICE facility upload: the district's facilities, the open identity-map row, validation and the load. */
class SpiceFacilityLinkRepositoryTest {

    private final FakeJdbc jdbc = new FakeJdbc();
    private final SpiceFacilityLinkRepository repository = new SpiceFacilityLinkRepository(jdbc.dataSource(), manager());

    @Test
    void theDistrictsActiveFacilitiesAreReadByDistrictCode() {
        jdbc.returns(row("id", 11L, "name", "Biral UHC", "fhir_id", "888341"));

        assertThat(repository.facilitiesOfDistrict(27)).containsExactly(new SpiceFacilityLinkRepository.UhisFacility(11, "Biral UHC", "888341"));
        assertThat(jdbc.last().sql()).contains("health_facility").contains("district").contains("hf.is_active = true")
                .contains("d.code = ?");
        assertThat(jdbc.last().values()).containsExactly("27");
    }

    @Test
    void aLineIsInsertedOrUpdatesTheOpenRow_withTheSpiceSourceAndPartition() {
        jdbc.returns(row("mapping_id", 5L));

        assertThat(repository.saveLine(27, "927002", "Organization/888341", "927002", "CANDIDATE", null, null)).isEqualTo(5L);

        assertThat(jdbc.last().sql()).startsWith("INSERT INTO simple_app_facility_identity_map")
                .contains("'SPICE_LINK'").contains("ON CONFLICT (partition_id, spice_legacy_fhir_id)")
                .contains("mapping_status IN ('CANDIDATE', 'INVALID')").endsWith("RETURNING mapping_id");
        assertThat(jdbc.last().values()).containsExactly("Organization/888341", "927002", "927002", "CANDIDATE", null, null, 27);
    }

    @Test
    void theEarliestActiveMappingOfEachFacilityIsReturned_inBatches() {
        jdbc.returns(row("uhis_fhir_id", "Organization/888341", "simpleapp_facility_id", "927002"),
                row("uhis_fhir_id", "Organization/888341", "simpleapp_facility_id", "other"))
                .returns(row("uhis_fhir_id", "Organization/3", "simpleapp_facility_id", "3"));

        Map<String, SpiceFacilityLinkRepository.ActiveFacility> active = repository.activeByOrganizations(
                List.of("Organization/888341", "Organization/2", "Organization/3", "Organization/888341"), 2);

        assertThat(active).containsOnly(
                Map.entry("Organization/888341", new SpiceFacilityLinkRepository.ActiveFacility("Organization/888341", "927002")),
                Map.entry("Organization/3", new SpiceFacilityLinkRepository.ActiveFacility("Organization/3", "3")));
        assertThat(jdbc.calls()).hasSize(2);
        assertThat(jdbc.call(0).sql()).contains("uhis_fhir_id IN (?, ?)").contains("mapping_status IN ('VALIDATED', 'CORRECTED')")
                .contains("ORDER BY mapping_id");
        assertThat(jdbc.call(0).values()).containsExactly("Organization/888341", "Organization/2");
        assertThat(jdbc.call(1).values()).containsExactly("Organization/3");
    }

    @Test
    void anIdIsOwnedAsSimpleAppId_orElseAsLegacyId_andTheLegacyQueryOnlyAsksForTheRest() {
        jdbc.returns(row("uhis_fhir_id", "Organization/1", "simpleapp_facility_id", "927002"))
                .returns(row("spice_legacy_fhir_id", "927003", "uhis_fhir_id", "Organization/2", "simpleapp_facility_id", "x"));

        Map<String, SpiceFacilityLinkRepository.ActiveFacility> owners = repository.activeBySimpleAppOrLegacy(
                List.of("927002", "927003", "927004"), 10);

        assertThat(owners).containsOnlyKeys("927002", "927003");
        assertThat(owners.get("927003").uhisFhirId()).isEqualTo("Organization/2");
        assertThat(jdbc.call(0).sql()).contains("simpleapp_facility_id IN (?, ?, ?)");
        assertThat(jdbc.call(1).sql()).contains("spice_legacy_fhir_id IN (?, ?)");
        assertThat(jdbc.call(1).values()).containsExactly("927003", "927004");
    }

    @Test
    void noIds_noQuery() {
        assertThat(repository.activeByOrganizations(List.of(), 10)).isEmpty();
        assertThat(repository.activeBySimpleAppOrLegacy(List.of(), 10)).isEmpty();
        assertThat(jdbc.calls()).isEmpty();
    }

    @Test
    void validatingACandidate_setsValidated_andRequeuesThatOrganization() {
        jdbc.returns(row("mapping_id", 5L, "uhis_fhir_id", "Organization/888341", "spice_legacy_fhir_id", "927002",
                "simpleapp_facility_id", "927002", "mapping_status", "CANDIDATE"))
                .returns().returns().returns().returns(row("resource_version", 4L)).returns();

        repository.validate(5L);

        assertThat(jdbc.call(0).sql()).contains("FOR UPDATE");
        assertThat(jdbc.calls().stream().map(FakeJdbc.Call::sql).toList()).anyMatch(sql -> sql.contains("mapping_status = 'VALIDATED'"));
        assertThat(jdbc.last().sql()).contains("simple_app_integration_outbox").contains("resource_type = 'Organization'")
                .contains("status = 'PENDING'").contains("status = 'BLOCKED'");
        assertThat(jdbc.last().values()).containsExactly("888341");
    }

    @Test
    void rowsParkedOnFacilitiesAreReleasedByOneStatementPerChunk() {
        assertThat(repository.requeueParkedOn(List.of("Organization/888341", "Organization/888342"), 1000)).isEqualTo(1);

        assertThat(jdbc.calls()).singleElement().satisfies(call -> {
            assertThat(call.sql()).contains("regexp_matches(b.last_error").contains("status = 'BLOCKED'");
            assertThat(call.values()).containsExactly("(Organization/888341)", "(Organization/888342)");
        });
    }

    @Test
    void noFacilities_noRelease() {
        assertThat(repository.requeueParkedOn(List.of(), 1000)).isZero();
        assertThat(jdbc.calls()).isEmpty();
    }

    private static PlatformTransactionManager manager() {
        PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        return manager;
    }
}

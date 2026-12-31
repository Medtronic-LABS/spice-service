package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceMemberLookupResponse.Member;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceOfflineSyncRepository;
import com.mdtlabs.coreplatform.adminservice.util.SpiceFhirLookup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p>
 * Finding a SPICE patient through the migration's offline-sync records: only with migration devices configured, only when the
 * record names one member, and only when that member is in the district, active, free of another base-entity-id and has exactly
 * one Patient.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
class SpiceOfflineSyncFallbackTest {

    private static final int DISTRICT = 49;
    private static final int BATCH_SIZE = 500;
    private static final String SPICE_ID = "43846";
    private static final Set<String> DEVICES = Set.of("device-a", "device-b");

    private final SpiceOfflineSyncRepository offlineSync = mock(SpiceOfflineSyncRepository.class);
    private final SpiceFhirLookup fhir = mock(SpiceFhirLookup.class);
    private final SpiceOfflineSyncFallback fallback = new SpiceOfflineSyncFallback(offlineSync, fhir, " device-a ,, device-b", BATCH_SIZE);

    @BeforeEach
    void nothingFound() {
        when(offlineSync.membersOf(any(), any(), anyInt())).thenReturn(Map.of());
        when(offlineSync.idsFromOtherDevices(any(), any(), anyInt())).thenReturn(Set.of());
        when(fhir.membersById(anyInt(), any())).thenReturn(new SpiceFhirLookup.Members(Map.of(), Map.of()));
    }

    private void recorded(String... members) {
        when(offlineSync.membersOf(any(), any(), anyInt())).thenReturn(Map.of(SPICE_ID, Set.of(members)));
    }

    private void member(Member member) {
        when(fhir.membersById(eq(DISTRICT), any())).thenReturn(new SpiceFhirLookup.Members(Map.of("501", member),
                Map.of("600", Set.of("4191964792"))));
    }

    private SpiceOfflineSyncFallback.Result resolve() {
        return fallback.resolve(DISTRICT, List.of(SPICE_ID), Map.of());
    }

    private void assertNotFound(SpicePatientLookupResult expected, SpiceOfflineSyncFallback.Result result) {
        assertThat(result.results()).containsOnly(Map.entry(SPICE_ID, expected));
        assertThat(result.patientsBySpiceId()).isEmpty();
    }

    @Test
    void oneUsableMember_givesItsPatient_andItsNationalIds() {
        recorded("501");
        member(new Member(true, Set.of(), Set.of("600")));

        SpiceOfflineSyncFallback.Result result = resolve();

        assertThat(result.results()).containsOnly(Map.entry(SPICE_ID, SpicePatientLookupResult.OFFLINE_SYNC_MATCH));
        assertThat(result.patientsBySpiceId()).containsOnly(Map.entry(SPICE_ID, Set.of("600")));
        assertThat(result.nationalIdsByPatient()).containsEntry("600", Set.of("4191964792"));
        verify(offlineSync).membersOf(List.of(SPICE_ID), DEVICES, BATCH_SIZE);
        verify(fhir).membersById(eq(DISTRICT), argThat(ids -> List.copyOf(ids).equals(List.of("501"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", " , ,"})
    void withoutAMigrationDevice_itIsOff_andReadsNothing(String devices) {
        SpiceOfflineSyncFallback off = new SpiceOfflineSyncFallback(offlineSync, fhir, devices, BATCH_SIZE);

        assertNotFound(SpicePatientLookupResult.OFFLINE_SYNC_DISABLED, off.resolve(DISTRICT, List.of(SPICE_ID), Map.of()));
        verifyNoInteractions(offlineSync, fhir);
    }

    @Test
    void anIdOnlyAPhoneUsed_isNotMatched_andNeitherIsOneNobodyUsed() {
        when(offlineSync.idsFromOtherDevices(List.of(SPICE_ID, "7"), DEVICES, BATCH_SIZE)).thenReturn(Set.of(SPICE_ID));

        SpiceOfflineSyncFallback.Result result = fallback.resolve(DISTRICT, List.of(SPICE_ID, "7"), Map.of());

        assertThat(result.results()).containsOnly(Map.entry(SPICE_ID, SpicePatientLookupResult.OFFLINE_SYNC_DEVICE_NOT_ALLOWED),
                Map.entry("7", SpicePatientLookupResult.OFFLINE_SYNC_NOT_FOUND));
        assertThat(result.patientsBySpiceId()).isEmpty();
        verify(fhir).membersById(eq(DISTRICT), argThat(java.util.Collection::isEmpty));
    }

    @Test
    void aRecordWithoutAFhirId_isReported_andFhirIsNotAskedForIt() {
        recorded();

        assertNotFound(SpicePatientLookupResult.OFFLINE_SYNC_MEMBER_ID_MISSING, resolve());
        verify(fhir).membersById(eq(DISTRICT), argThat(java.util.Collection::isEmpty));
    }

    @Test
    void severalMembersForOneSpiceId_areAmbiguous_andNoneIsChosen() {
        recorded("501", "502");

        assertNotFound(SpicePatientLookupResult.OFFLINE_SYNC_AMBIGUOUS, resolve());
        verify(fhir).membersById(eq(DISTRICT), argThat(java.util.Collection::isEmpty));
    }

    @Test
    void aMemberInFhirThatCarriesTheIdButIsNotTheRecordedOne_makesItAmbiguous() {
        recorded("501");
        member(new Member(true, Set.of(), Set.of("600")));

        assertNotFound(SpicePatientLookupResult.OFFLINE_SYNC_AMBIGUOUS,
                fallback.resolve(DISTRICT, List.of(SPICE_ID), Map.of(SPICE_ID, Set.of("999"))));
    }

    @Test
    void aMemberThatIsNotInTheDistrict_isNotFound() {
        recorded("501");

        assertNotFound(SpicePatientLookupResult.MEMBER_NOT_FOUND, resolve());
    }

    @Test
    void anInactiveMember_isRefused() {
        recorded("501");
        member(new Member(false, Set.of(), Set.of("600")));

        assertNotFound(SpicePatientLookupResult.MEMBER_INACTIVE, resolve());
    }

    @Test
    void aMemberThatCarriesAnotherBaseEntityId_isAConflict_itsOwnIsFine() {
        recorded("501");
        member(new Member(true, Set.of("9"), Set.of("600")));
        assertNotFound(SpicePatientLookupResult.MEMBER_ID_CONFLICT, resolve());

        member(new Member(true, Set.of(SPICE_ID, "9"), Set.of("600")));
        assertNotFound(SpicePatientLookupResult.MEMBER_ID_CONFLICT, resolve());

        member(new Member(true, Set.of(SPICE_ID), Set.of("600")));
        assertThat(resolve().results()).containsEntry(SPICE_ID, SpicePatientLookupResult.OFFLINE_SYNC_MATCH);
    }

    @Test
    void aMemberWithoutAPatient_orWithSeveral_isRefused() {
        recorded("501");
        member(new Member(true, Set.of(), Set.of()));
        assertNotFound(SpicePatientLookupResult.MEMBER_WITHOUT_PATIENT, resolve());

        member(new Member(true, null, null));
        assertNotFound(SpicePatientLookupResult.MEMBER_WITHOUT_PATIENT, resolve());

        member(new Member(true, Set.of(), Set.of("600", "601")));
        assertNotFound(SpicePatientLookupResult.MEMBER_WITH_SEVERAL_PATIENTS, resolve());
    }
}

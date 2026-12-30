package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppAuditConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.exception.SpiceLinkConflictException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceLinkRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceLinkRepository.ActiveLink;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceLinkServiceImpl.PatientLine;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.util.SpiceFhirLookup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p>
 * Matching and storing a SPICE patient upload in admin-service: one match, none, several, a conflict, a failed SPICE push,
 * an existing mapping, a dry run that writes nothing, and a FHIR lookup failure. A patient FHIR does not know by base-entity-id
 * goes through the offline-sync fallback into the same decision and storage. simple-app-service is not a collaborator.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
class SpicePatientLinkProcessorTest {

    private static final int DISTRICT = 49;
    private static final int BATCH_SIZE = 500;

    private final SpiceFhirLookup fhir = mock(SpiceFhirLookup.class);
    private final SpiceOfflineSyncFallback offlineSync = mock(SpiceOfflineSyncFallback.class);
    private final SimpleAppSpiceLinkRepository links = mock(SimpleAppSpiceLinkRepository.class);
    private final SimpleAppAuditLogger audit = mock(SimpleAppAuditLogger.class);
    private final SpicePatientLinkProcessor processor = new SpicePatientLinkProcessor(fhir, offlineSync, links, audit, BATCH_SIZE);

    @BeforeEach
    void oneMatch() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of("43846", Set.of("600")), Map.of()));
        when(offlineSync.resolve(anyInt(), any(), any())).thenReturn(new SpiceOfflineSyncFallback.Result(
                Map.of("43846", SpicePatientLookupResult.OFFLINE_SYNC_DISABLED), Map.of(), Map.of()));
        when(links.activeByPatients(any(), anyInt())).thenReturn(Map.of());
        when(links.activeByLegacyOrSimpleApp(any(), anyInt())).thenReturn(Map.of());
        when(links.saveLine(anyInt(), any(), any(), any(), any(), any(), any())).thenReturn(5L);
        when(links.requeueParkedOn(any(), anyInt())).thenReturn(0);
        when(links.pushFailedPatientsOf(DISTRICT)).thenReturn(List.of());
    }

    private static SpiceFhirLookup.PatientMatches matches(Map<String, Set<String>> patients, Map<String, Set<String>> nationalIds) {
        return new SpiceFhirLookup.PatientMatches(patients, nationalIds, Map.of());
    }

    @Test
    void aDryRunWithOneMatch_reportsIt_andWritesNothing() {
        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, true, "superuser", List.of(success()));

        assertThat(response.dryRun()).isTrue();
        assertThat(response.releasedRows()).isNull();
        assertThat(response.outcomeCounts()).containsEntry(SimpleAppSpiceLinkConstants.OUTCOME_LINKED, 1L);
        assertThat(response.lines()).isEmpty();
        verify(fhir).patientsByBaseEntityId(eq(DISTRICT), any());
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), any(), any(), any());
        verify(links, never()).supersedeOpen(anyInt(), any());
        verify(links, never()).validate(anyLong());
        verify(links, never()).requeueParkedOn(nonEmpty(), anyInt());
        verifyNoInteractions(audit);
    }

    @Test
    void aLiveUploadWithOneMatch_storesTheLegacyIdAsTheSimpleAppId_andValidatesIt() {
        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        verify(links).saveLine(DISTRICT, "752892", "Patient/600", "752892", SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE, null, null);
        verify(links).validate(5L);
        verify(links).requeueParkedOn(List.of("Patient/600"), BATCH_SIZE);
        assertThat(response.outcomeCounts()).containsEntry(SimpleAppSpiceLinkConstants.OUTCOME_LINKED, 1L);
        assertThat(response.lines()).isEmpty();
        verify(audit).spiceLinkLoaded(DISTRICT, "superuser", 1, 1L, 0L, 0);
    }

    @Test
    void noUhisPatient_isInvalid_andStoredThatWay() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of(), Map.of()));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).singleElement().satisfies(line -> {
            assertThat(line.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT);
            assertThat(line.uhisId()).isNull();
            assertThat(line.mappingId()).isEqualTo(5L);
        });
        verify(links).saveLine(eq(DISTRICT), eq("752892"), isNull(), isNull(), eq(SimpleAppSpiceLinkConstants.OUTCOME_INVALID),
                eq(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT), anyString());
    }

    @Test
    void severalUhisPatients_areMultipleMatches() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of("43846", Set.of("600", "601")), Map.of()));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES);
        verify(links).saveLine(eq(DISTRICT), eq("752892"), isNull(), isNull(), eq(SimpleAppSpiceLinkConstants.OUTCOME_INVALID),
                eq(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES), anyString());
    }

    @Test
    void theIdentityMapIsReadOnceForTheWholeUpload_notPerRecord() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(
                Map.of("43846", Set.of("600"), "43847", Set.of("601"), "43848", Set.of("602", "603")), Map.of()));

        processor.link(DISTRICT, true, "superuser", List.of(success(),
                new PatientLine(2, 43847L, " 752893 ", "Patient", "SUCCESS", null, null, null),
                new PatientLine(3, 43848L, "752894", "Patient", "SUCCESS", null, null, null),
                new PatientLine(4, 43849L, "752895", "Patient", "SUCCESS", null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, "bad")));

        verify(links).activeByPatients(org.mockito.ArgumentMatchers.argThat(refs -> refs.size() == 2
                && refs.containsAll(List.of("Patient/600", "Patient/601"))), eq(BATCH_SIZE));
        verify(links).activeByLegacyOrSimpleApp(List.of("752892", "752893", "752894"), BATCH_SIZE);
        verify(links, never()).activeByPatient(anyString());
    }

    @Test
    void aLegacyIdAlreadyMapped_isAConflict() {
        when(links.activeByLegacyOrSimpleApp(any(), anyInt())).thenReturn(Map.of("752892", new ActiveLink("Patient/1", "752892")));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
        verify(links).saveLine(eq(DISTRICT), eq("752892"), eq("Patient/600"), isNull(), eq(SimpleAppSpiceLinkConstants.OUTCOME_INVALID),
                eq(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT), anyString());
        verify(links, never()).validate(anyLong());
    }

    @Test
    void aFailedSpicePush_isStoredAndNotSent() {
        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser",
                List.of(new PatientLine(1, 43846L, "752892", "Patient", "FAILURE", null, null, null)));

        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceLinkConstants.OUTCOME_SPICE_PUSH_FAILED);
        verify(links).saveLine(eq(DISTRICT), eq("752892"), eq("Patient/600"), isNull(), eq(SimpleAppSpiceLinkConstants.OUTCOME_INVALID),
                eq(SimpleAppSpiceLinkConstants.OUTCOME_SPICE_PUSH_FAILED), anyString());
    }

    @Test
    void anExistingValidatedMapping_isKept_andTheOpenRowIsClosed() {
        when(links.activeByPatients(any(), anyInt())).thenReturn(Map.of("Patient/600", new ActiveLink("Patient/600", "752892")));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED);
        verify(links).supersedeOpen(DISTRICT, "752892");
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), any(), any(), any());
        verify(links, never()).validate(anyLong());
        verify(links).requeueParkedOn(List.of("Patient/600"), BATCH_SIZE);
    }

    @Test
    void aLiveUpload_requeuesThePushFailedPatients_andAuditsTheUpload_withoutTouchingTheDistrict() {
        when(links.pushFailedPatientsOf(DISTRICT)).thenReturn(List.of("Patient/700"));
        when(links.requeueParkedOn(List.of("Patient/700"), BATCH_SIZE)).thenReturn(2);

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.releasedRows()).isEqualTo(2);
        verify(links).requeueParkedOn(List.of("Patient/700"), BATCH_SIZE);
        verify(audit).spiceLinkLoaded(DISTRICT, "superuser", 1, 1L, 0L, 2);
    }

    @Test
    void theLinkedPatientsAreReleasedTogether_afterTheRecords_notOnePerRecord() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(
                Map.of("43846", Set.of("600"), "43847", Set.of("601"), "43848", Set.of("602", "603")), Map.of()));

        processor.link(DISTRICT, false, "superuser", List.of(success(),
                new PatientLine(2, 43847L, "752893", "Patient", "SUCCESS", null, null, null),
                new PatientLine(3, 43848L, "752894", "Patient", "SUCCESS", null, null, null)));

        verify(links).requeueParkedOn(List.of("Patient/600", "Patient/601"), BATCH_SIZE);
    }

    @Test
    void anUploadFailingPartWay_stillReleasesThePatientsLinkedSoFar_andRethrows() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(
                Map.of("43846", Set.of("600"), "43847", Set.of("601")), Map.of()));
        when(links.saveLine(eq(DISTRICT), eq("752893"), any(), any(), any(), any(), any())).thenThrow(new IllegalStateException("db down"));
        var records = List.of(success(), new PatientLine(2, 43847L, "752893", "Patient", "SUCCESS", null, null, null));

        assertThatThrownBy(() -> processor.link(DISTRICT, false, "superuser", records)).hasMessage("db down");

        verify(links).requeueParkedOn(List.of("Patient/600"), BATCH_SIZE);
        verifyNoInteractions(audit);
    }

    @Test
    void aReleaseFailureDuringAFailedUpload_doesNotHideTheOriginalFailure() {
        org.mockito.Mockito.doThrow(new IllegalStateException("db down")).when(links).validate(5L);
        when(links.requeueParkedOn(any(), anyInt())).thenThrow(new IllegalStateException("release failed"));
        var records = List.of(success());

        assertThatThrownBy(() -> processor.link(DISTRICT, false, "superuser", records)).hasMessage("db down");
    }

    private static List<String> nonEmpty() {
        return org.mockito.ArgumentMatchers.argThat(references -> references != null && !references.isEmpty());
    }

    @Test
    void theIdentityRulesRefusingACandidate_storesAConflict() {
        org.mockito.Mockito.doThrow(new SpiceLinkConflictException("taken")).when(links).validate(5L);

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).singleElement().satisfies(line -> {
            assertThat(line.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
            assertThat(line.mappingId()).isEqualTo(5L);
        });
        verify(links).markInvalid(eq(5L), eq(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT), anyString());
    }

    @Test
    void aDuplicateCandidate_isStoredAsAConflict() {
        when(links.saveLine(DISTRICT, "752892", "Patient/600", "752892", SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE, null, null))
                .thenThrow(new DuplicateKeyException("candidate"));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
        verify(links).saveLine(eq(DISTRICT), eq("752892"), eq("Patient/600"), isNull(), eq(SimpleAppSpiceLinkConstants.OUTCOME_INVALID),
                eq(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT), anyString());
    }

    @Test
    void aFhirFailure_writesNothing() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenThrow(new SimpleAppIntegrationException(HttpStatus.SERVICE_UNAVAILABLE,
                SimpleAppSpiceLinkConstants.ERR_FHIR_SERVICE, "fhir-mapper could not be reached or did not answer in time"));

        var records = List.of(success());
        assertThatThrownBy(() -> processor.link(DISTRICT, false, "superuser", records)).isInstanceOf(SimpleAppIntegrationException.class);
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), any(), any(), any());
        verify(links, never()).requeueParkedOn(nonEmpty(), anyInt());
        verifyNoInteractions(audit);
    }

    @Test
    void aDifferingNationalId_inADryRun_isReportedNotLinked_andWritesNothing() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of("43846", Set.of("600")),
                Map.of("600", Set.of("111"))));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, true, "superuser", List.of(success()));

        assertThat(response.warningCounts()).containsEntry(SimpleAppSpiceLinkConstants.WARNING_NATIONAL_ID_DIFFERS, 1L);
        assertThat(response.outcomeCounts()).containsEntry(SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS, 1L)
                .doesNotContainKey(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);
        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS);
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), any(), any(), any());
        verifyNoInteractions(audit);
    }

    @Test
    void aDifferingNationalId_isStoredInvalid_andNeverValidated() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of("43846", Set.of("600")),
                Map.of("600", Set.of("111"))));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).singleElement().satisfies(line -> {
            assertThat(line.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS);
            assertThat(line.mappingId()).isEqualTo(5L);
        });
        verify(links).saveLine(eq(DISTRICT), eq("752892"), eq("Patient/600"), isNull(), eq(SimpleAppSpiceLinkConstants.OUTCOME_INVALID),
                eq(SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS), anyString());
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), eq(SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE), any(), any());
        verify(links, never()).validate(anyLong());
        verify(audit).spiceLinkLoaded(DISTRICT, "superuser", 1, 0L, 1L, 0);
    }

    // ---- the offline-sync fallback ----

    private void onlyTheFallbackFinds(String patientId, Map<String, Set<String>> nationalIds) {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of(), Map.of()));
        when(offlineSync.resolve(eq(DISTRICT), any(), any())).thenReturn(new SpiceOfflineSyncFallback.Result(
                Map.of("43846", SpicePatientLookupResult.OFFLINE_SYNC_MATCH), Map.of("43846", Set.of(patientId)), nationalIds));
    }

    @Test
    void aPatientFhirKnows_isNeverLookedForInTheOfflineSyncRecords_norIsAMultipleMatch() {
        SimpleAppSpiceUploadResponse one = processor.link(DISTRICT, true, "superuser", List.of(success()));
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of("43846", Set.of("600", "601")), Map.of()));
        SimpleAppSpiceUploadResponse several = processor.link(DISTRICT, true, "superuser", List.of(success()));

        assertThat(one.lookupCounts()).containsOnly(Map.entry("FHIR_MATCH", 1L));
        assertThat(several.lookupCounts()).containsOnly(Map.entry("FHIR_MULTIPLE_MATCHES", 1L));
        verifyNoInteractions(offlineSync);
    }

    @Test
    void onlyTheIdsFhirDoesNotKnow_goToTheFallback_withTheMembersThatCarryThem() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(new SpiceFhirLookup.PatientMatches(
                Map.of("43846", Set.of("600")), Map.of(), Map.of("43847", Set.of("502"))));
        when(offlineSync.resolve(anyInt(), any(), any())).thenReturn(new SpiceOfflineSyncFallback.Result(
                Map.of("43847", SpicePatientLookupResult.OFFLINE_SYNC_NOT_FOUND), Map.of(), Map.of()));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, true, "superuser", List.of(success(),
                new PatientLine(2, 43847L, "752893", "Patient", "SUCCESS", null, null, null),
                new PatientLine(3, 43848L, "752894", "Observation", "SUCCESS", null, null, null),
                new PatientLine(4, 43849L, "752895", "Patient", "SUCCESS", null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, "bad")));

        verify(offlineSync).resolve(DISTRICT, List.of("43847"), Map.of("43847", Set.of("502")));
        assertThat(response.lookupCounts()).containsOnly(Map.entry("FHIR_MATCH", 1L), Map.entry("OFFLINE_SYNC_NOT_FOUND", 1L));
        assertThat(response.lines()).extracting(SimpleAppSpiceUploadResponse.Line::lookup)
                .containsExactly("OFFLINE_SYNC_NOT_FOUND", null, null);
    }

    @Test
    void aFallbackMatch_isStoredValidatedAndReleasedLikeAnyOther_andListedForReview() {
        onlyTheFallbackFinds("600", Map.of());

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        verify(links).saveLine(DISTRICT, "752892", "Patient/600", "752892", SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE, null, null);
        verify(links).validate(5L);
        verify(links).requeueParkedOn(List.of("Patient/600"), BATCH_SIZE);
        verify(audit).spiceLinkLoaded(DISTRICT, "superuser", 1, 1L, 0L, 0);
        assertThat(response.outcomeCounts()).containsOnly(Map.entry(SimpleAppSpiceLinkConstants.OUTCOME_LINKED, 1L));
        assertThat(response.lookupCounts()).containsOnly(Map.entry("OFFLINE_SYNC_MATCH", 1L));
        assertThat(response.lines()).singleElement().satisfies(line -> {
            assertThat(line.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);
            assertThat(line.uhisId()).isEqualTo("600");
            assertThat(line.lookup()).isEqualTo("OFFLINE_SYNC_MATCH");
        });
    }

    @Test
    void aDryRunThroughTheFallback_reportsTheMatch_andWritesNothing() {
        onlyTheFallbackFinds("600", Map.of());

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, true, "superuser", List.of(success()));

        assertThat(response.lookupCounts()).containsOnly(Map.entry("OFFLINE_SYNC_MATCH", 1L));
        assertThat(response.lines()).singleElement().satisfies(line -> assertThat(line.mappingId()).isNull());
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), any(), any(), any());
        verify(links, never()).supersedeOpen(anyInt(), any());
        verify(links, never()).validate(anyLong());
        verify(links, never()).markInvalid(anyLong(), any(), any());
        verify(links, never()).requeueParkedOn(nonEmpty(), anyInt());
        verifyNoInteractions(audit);
    }

    @Test
    void aFallbackMatch_stillFailsOnADifferingNationalId() {
        onlyTheFallbackFinds("600", Map.of("600", Set.of("111")));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.outcomeCounts()).containsOnly(Map.entry(SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS, 1L));
        verify(links, never()).validate(anyLong());
    }

    @Test
    void aFallbackMatch_stillFailsOnAnExistingMapping_andIsKeptWhenItIsTheSameOne() {
        onlyTheFallbackFinds("600", Map.of());
        when(links.activeByPatients(any(), anyInt())).thenReturn(Map.of("Patient/600", new ActiveLink("Patient/600", "111")));
        assertThat(processor.link(DISTRICT, false, "superuser", List.of(success())).outcomeCounts())
                .containsOnly(Map.entry(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, 1L));

        when(links.activeByPatients(any(), anyInt())).thenReturn(Map.of("Patient/600", new ActiveLink("Patient/600", "752892")));
        assertThat(processor.link(DISTRICT, false, "superuser", List.of(success())).outcomeCounts())
                .containsOnly(Map.entry(SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED, 1L));
        verify(links, never()).validate(anyLong());
    }

    @Test
    void twoSpicePatientsWithTheSameUhisPatient_areNotLinked_whenOneCameFromTheFallback() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of("43847", Set.of("600")), Map.of()));
        when(offlineSync.resolve(eq(DISTRICT), any(), any())).thenReturn(new SpiceOfflineSyncFallback.Result(
                Map.of("43846", SpicePatientLookupResult.OFFLINE_SYNC_MATCH), Map.of("43846", Set.of("600")), Map.of()));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success(),
                new PatientLine(2, 43847L, "752893", "Patient", "SUCCESS", null, null, null)));

        assertThat(response.outcomeCounts()).doesNotContainKey(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);
        verify(links, never()).validate(anyLong());
    }

    @Test
    void anUnusableFallbackRecord_isStoredInvalidWithItsReason() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of(), Map.of()));
        when(offlineSync.resolve(eq(DISTRICT), any(), any())).thenReturn(new SpiceOfflineSyncFallback.Result(
                Map.of("43846", SpicePatientLookupResult.OFFLINE_SYNC_AMBIGUOUS), Map.of(), Map.of()));

        SimpleAppSpiceUploadResponse response = processor.link(DISTRICT, false, "superuser", List.of(success()));

        assertThat(response.lines()).singleElement().satisfies(line -> {
            assertThat(line.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES);
            assertThat(line.lookup()).isEqualTo("OFFLINE_SYNC_AMBIGUOUS");
        });
        verify(links).saveLine(DISTRICT, "752892", null, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID,
                SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES, SpicePatientLookupResult.OFFLINE_SYNC_AMBIGUOUS.reason());
    }

    @Test
    void aFallbackThatFails_failsTheUploadBeforeAnythingIsStored() {
        when(fhir.patientsByBaseEntityId(eq(DISTRICT), any())).thenReturn(matches(Map.of(), Map.of()));
        when(offlineSync.resolve(anyInt(), any(), any())).thenThrow(new IllegalStateException("offline_sync down"));
        var records = List.of(success());

        assertThatThrownBy(() -> processor.link(DISTRICT, false, "superuser", records)).hasMessage("offline_sync down");
        verify(links, never()).saveLine(anyInt(), any(), any(), any(), any(), any(), any());
        verifyNoInteractions(audit);
    }

    @Test
    void theAuditEventNameMatchesTheSharedLog() {
        assertThat(SimpleAppAuditConstants.EVENT_SPICE_LINK_LOADED).isEqualTo("SPICE_LINK_LOADED");
        assertThat(SimpleAppSpiceLinkConstants.blockerMarker("Patient/600")).isEqualTo("(Patient/600)");
    }

    private static PatientLine success() {
        return new PatientLine(1, 43846L, "752892", "Patient", "SUCCESS", "4191964792", null, null);
    }
}

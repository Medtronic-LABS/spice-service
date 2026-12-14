package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppAuditConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SpiceLinkConflictException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.RowSnapshot;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.UhisFacility;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.Validation;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceFacilityServiceImpl.SiteLine;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger.FacilityRow;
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
import static org.mockito.Mockito.when;

/** Dry-run and live facility linking, including a match, a miss, a conflict, and no call that writes on a dry run. */
class SpiceFacilityLinkProcessorTest {

    private static final int DISTRICT = 27;
    private static final int BATCH_SIZE = 500;
    private static final UhisFacility BIRAL = new UhisFacility(200, "Biral UHC", "888341");

    private final SpiceFhirLookup fhir = mock(SpiceFhirLookup.class);
    private final SpiceFacilityLinkRepository facilities = mock(SpiceFacilityLinkRepository.class);
    private final SimpleAppAuditLogger audit = mock(SimpleAppAuditLogger.class);
    private final SpiceFacilityLinkProcessor processor = new SpiceFacilityLinkProcessor(fhir, facilities, audit, BATCH_SIZE);

    @BeforeEach
    void dinajpur() {
        when(facilities.facilitiesOfDistrict(DISTRICT)).thenReturn(List.of(BIRAL));
        when(fhir.liveOrganizationIds(any())).thenReturn(Set.of("888341"));
        when(facilities.activeByOrganizations(any(), anyInt())).thenReturn(Map.of());
        when(facilities.activeBySimpleAppOrLegacy(any(), anyInt())).thenReturn(Map.of());
        when(facilities.fillPendingRegistration(anyInt(), anyString(), anyString(), anyString())).thenReturn(Optional.empty());
        when(facilities.saveLine(anyInt(), anyString(), any(), any(), anyString(), any(), any())).thenReturn(9L);
        when(facilities.validate(9L)).thenReturn(new Validation(new RowSnapshot(9, "Organization/888341", "927002", "927002", "CANDIDATE"), List.of()));
    }

    @Test
    void aDryRun_writesNothing() {
        SimpleAppSpiceUploadResponse report = processor.link(DISTRICT, true, "superuser",
                List.of(site(1, "Biral UHC", "927002"), site(2, "Nowhere", "927003")));

        assertThat(report.outcomeCounts()).containsEntry(SimpleAppSpiceFacilityConstants.OUTCOME_LINKED, 1L)
                .containsEntry(SimpleAppSpiceFacilityConstants.OUTCOME_NO_MATCH, 1L);
        assertThat(report.releasedRows()).isNull();
        verify(facilities, never()).saveLine(anyInt(), anyString(), any(), any(), anyString(), any(), any());
        verify(audit, never()).spiceFacilityLoaded(anyInt(), anyString(), anyInt(), anyLong(), anyLong());
    }

    @Test
    void aLiveUpload_storesTheOrganizationIdAsTheSimpleAppId_andValidatesIt() {
        SimpleAppSpiceUploadResponse report = processor.link(DISTRICT, false, "superuser", List.of(site(1, "Biral UHC", "927002")));

        verify(facilities).saveLine(DISTRICT, "927002", "Organization/888341", "927002", "CANDIDATE", null, null);
        verify(facilities).validate(9L);
        verify(facilities).requeueParkedOn(List.of("Organization/888341"), BATCH_SIZE);
        verify(audit).spiceFacilityLoaded(DISTRICT, "superuser", 1, 1L, 0L);
        assertThat(report.releasedRows()).isZero();
        assertThat(report.lines()).isEmpty();
        assertThat(report.outcomeCounts()).containsEntry(SimpleAppSpiceFacilityConstants.OUTCOME_LINKED, 1L);
    }

    @Test
    void theFacilityMapIsReadOnceForTheWholeUpload_onlyForLiveFacilities() {
        when(facilities.facilitiesOfDistrict(DISTRICT)).thenReturn(List.of(BIRAL, new UhisFacility(201, "Old UHC", "999"),
                new UhisFacility(202, "No FHIR UHC", null)));

        processor.link(DISTRICT, true, "superuser", List.of(site(1, "Biral UHC", " 927002 "), site(2, "Nowhere", "927003")));

        verify(facilities).activeByOrganizations(List.of("Organization/888341"), BATCH_SIZE);
        verify(facilities).activeBySimpleAppOrLegacy(List.of("927002", "927003"), BATCH_SIZE);
    }

    @Test
    void anExistingValidatedMapping_isKept() {
        when(facilities.activeByOrganizations(any(), anyInt()))
                .thenReturn(Map.of("Organization/888341", new SpiceFacilityLinkRepository.ActiveFacility("Organization/888341", "927002")));
        when(facilities.activeBySimpleAppOrLegacy(any(), anyInt()))
                .thenReturn(Map.of("927002", new SpiceFacilityLinkRepository.ActiveFacility("Organization/888341", "927002")));

        SimpleAppSpiceUploadResponse report = processor.link(DISTRICT, false, "superuser", List.of(site(1, "Biral UHC", "927002")));

        assertThat(report.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceFacilityConstants.OUTCOME_ALREADY_LINKED);
        verify(facilities).supersedeOpen(DISTRICT, "927002");
        verify(facilities, never()).saveLine(anyInt(), anyString(), any(), any(), anyString(), any(), any());
        verify(facilities).requeueParkedOn(List.of("Organization/888341"), BATCH_SIZE);
    }

    @Test
    void anUploadFailingPartWay_stillReleasesTheFacilitiesLinkedSoFar() {
        when(facilities.facilitiesOfDistrict(DISTRICT)).thenReturn(List.of(BIRAL, new UhisFacility(201, "Ulipur UHC", "888342")));
        when(fhir.liveOrganizationIds(any())).thenReturn(Set.of("888341", "888342"));
        when(facilities.saveLine(eq(DISTRICT), eq("927003"), any(), any(), anyString(), any(), any())).thenThrow(new IllegalStateException("db down"));
        var sites = List.of(site(1, "Biral UHC", "927002"), site(2, "Ulipur UHC", "927003"));

        assertThatThrownBy(() -> processor.link(DISTRICT, false, "superuser", sites)).hasMessage("db down");

        verify(facilities).requeueParkedOn(List.of("Organization/888341"), BATCH_SIZE);
    }

    @Test
    void aReleaseFailure_isLogged_andTheUploadStillSucceeds() {
        when(facilities.requeueParkedOn(any(), anyInt())).thenThrow(new IllegalStateException("release failed"));

        SimpleAppSpiceUploadResponse report = processor.link(DISTRICT, false, "superuser", List.of(site(1, "Biral UHC", "927002")));

        assertThat(report.outcomeCounts()).containsEntry(SimpleAppSpiceFacilityConstants.OUTCOME_LINKED, 1L);
        verify(audit).spiceFacilityLoaded(DISTRICT, "superuser", 1, 1L, 0L);
    }

    @Test
    void aMatchTheIdentityRulesRefuse_isStoredAsAConflict() {
        when(facilities.validate(9L)).thenThrow(new SpiceLinkConflictException("taken"));
        when(facilities.markInvalid(eq(9L), eq(SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT), anyString()))
                .thenReturn(new RowSnapshot(9, "Organization/888341", "927002", "927002", "CANDIDATE"));

        SimpleAppSpiceUploadResponse report = processor.link(DISTRICT, false, "superuser", List.of(site(1, "Biral UHC", "927002")));

        assertThat(report.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT);
        verify(audit).facilitySpiceRow(eq(9L), eq(SimpleAppAuditConstants.EVENT_INVALIDATED), eq("superuser"), anyString(),
                eq(new FacilityRow(SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE, "927002", "927002")),
                eq(new FacilityRow(SimpleAppSpiceLinkConstants.OUTCOME_INVALID, "927002", "927002")));
    }

    @Test
    void aDuplicateCandidate_isStoredAsAConflict() {
        when(facilities.saveLine(DISTRICT, "927002", "Organization/888341", "927002", "CANDIDATE", null, null))
                .thenThrow(new DuplicateKeyException("candidate_uq"));

        SimpleAppSpiceUploadResponse report = processor.link(DISTRICT, false, "superuser", List.of(site(1, "Biral UHC", "927002")));

        assertThat(report.lines()).extracting(SimpleAppSpiceUploadResponse.Line::outcome)
                .containsExactly(SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT);
        verify(facilities).saveLine(eq(DISTRICT), eq("927002"), eq("Organization/888341"), isNull(), eq("INVALID"),
                eq(SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT), anyString());
    }

    private static SiteLine site(int line, String name, String organizationId) {
        return new SiteLine(line, 700L + line, name, organizationId, "SUCCESS", null, null);
    }
}

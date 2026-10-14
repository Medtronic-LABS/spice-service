package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientStatus;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientStatusRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientStatusRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusBatch;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusBatchContextHolder;

/**
 * <p>
 * PatientStatusServiceImplTest covers the batched persistence of patient statuses, which is
 * written as a single saveAll rather than a save per row.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientStatusServiceImplTest {

    private static final List<String> ENCOUNTER_TYPES = List.of(TestConstants.ICCM);

    private static final List<String> PATIENT_STATUSES = List.of(TestConstants.ON_TREATMENT);

    @InjectMocks
    private PatientStatusServiceImpl patientStatusService;

    @Mock
    private PatientStatusRepository patientStatusRepository;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @AfterEach
    void clearBatchContext() {
        // A batch left set would leak into whichever test runs next on this thread.
        PatientStatusBatchContextHolder.clear();
    }

    @Test
    void closePatientStatus_withActiveBatchForSameMember_operatesInMemoryWithoutQueryingRepository() {
        //given
        PatientStatus first = buildPatientStatus(TestConstants.ONE, TestConstants.ICCM);
        PatientStatus other = buildPatientStatus(TestConstants.TWO, TestConstants.MALARIA);
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID, List.of(first, other));
        PatientStatusBatchContextHolder.set(batch);

        //when
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, TestConstants.TWO, ENCOUNTER_TYPES,
                PATIENT_STATUSES, null, null);

        //then - no repository round trip, the matching in-memory row was updated and marked dirty
        verify(patientStatusRepository, never())
                .findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(any(), any(), any());
        verify(patientStatusRepository, never()).saveAll(any());
        assertEquals(Constants.RECOVERED, first.getPatientStatus());
        assertNotEquals(Constants.RECOVERED, other.getPatientStatus());
        assertEquals(1, batch.getDirty().size());
        Assertions.assertTrue(batch.getDirty().contains(first));
    }

    @Test
    void savePatientStatus_withActiveBatchForSameMember_operatesInMemoryWithoutQueryingRepository() {
        //given
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID, new ArrayList<>());
        PatientStatusBatchContextHolder.set(batch);
        PatientStatusRequestDTO request = new PatientStatusRequestDTO();
        request.setMemberId(TestConstants.MEMBER_ID);
        request.setEncounterName(TestConstants.ICCM);
        request.setEncounterType(TestConstants.ICCM);
        request.setPatientId(TestConstants.STRING_ONE);
        request.setPatientStatus(Constants.REFERRED);
        request.setProvenance(new ProvenanceDTO());

        //when
        patientStatusService.savePatientStatus(request);

        //then - no repository round trip, new row added straight into the batch and marked dirty
        verify(patientStatusRepository, never()).findByMemberIdAndEncounterNameAndIsActiveTrueAndIsDeletedFalse(any(), any());
        verify(patientStatusRepository, never()).save(any());
        assertEquals(1, batch.getAll().size());
        assertEquals(1, batch.getDirty().size());
        assertEquals(Constants.REFERRED, batch.getAll().get(0).getPatientStatus());
    }

    /**
     * UHIS-2713 review (P2, "the core correctness claim of the refactor"): a savePatientStatus
     * that creates a new row must be visible to a closePatientStatus later in the same batch,
     * without either one going back to the DB - matching the old sequential DB semantics where a
     * save was already committed by the time a later call in the same request queried for it.
     */
    @Test
    void savePatientStatus_thenClosePatientStatus_inSameBatch_seesTheJustSavedRow() {
        //given
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID, new ArrayList<>());
        PatientStatusBatchContextHolder.set(batch);
        PatientStatusRequestDTO request = new PatientStatusRequestDTO();
        request.setMemberId(TestConstants.MEMBER_ID);
        request.setEncounterName(TestConstants.ICCM);
        request.setEncounterType(TestConstants.ICCM);
        request.setPatientId(TestConstants.STRING_ONE);
        request.setPatientStatus(Constants.REFERRED);
        request.setProvenance(new ProvenanceDTO());

        //when
        patientStatusService.savePatientStatus(request);
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, null, List.of(TestConstants.ICCM),
                List.of(Constants.REFERRED), null, null);

        //then - closePatientStatus found and recovered the row savePatientStatus just created,
        // entirely in memory
        verify(patientStatusRepository, never()).findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(any(), any(), any());
        verify(patientStatusRepository, never()).saveAll(any());
        assertEquals(1, batch.getAll().size());
        assertEquals(Constants.RECOVERED, batch.getAll().get(0).getPatientStatus());
        assertEquals(1, batch.getDirty().size());
    }

    @Test
    void closePatientStatus_withBatchForADifferentMember_fallsBackToRepository() {
        //given - a batch is active, but for a different member than this call targets
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.STRING_ONE, new ArrayList<>());
        PatientStatusBatchContextHolder.set(batch);
        when(patientStatusRepository.findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(
                TestConstants.MEMBER_ID, ENCOUNTER_TYPES, PATIENT_STATUSES)).thenReturn(List.of());

        //when
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, null, ENCOUNTER_TYPES, PATIENT_STATUSES, null, null);

        //then
        verify(patientStatusRepository).saveAll(anyList());
        Assertions.assertTrue(batch.getDirty().isEmpty());
    }

    @Test
    void closePatientStatus_withUnloadedActiveBatch_lazilyLoadsOnFirstUseOnly() {
        //given - a batch set up before any assessment type is known to touch patient_status at all
        PatientStatus existing = buildPatientStatus(TestConstants.ONE, TestConstants.ICCM);
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID);
        PatientStatusBatchContextHolder.set(batch);
        Assertions.assertFalse(batch.isLoaded());
        when(patientStatusRepository.findByMemberIdAndIsActiveTrueAndIsDeletedFalseOrderByUpdatedAtDesc(TestConstants.MEMBER_ID))
                .thenReturn(List.of(existing));

        //when - two separate calls in the same "request" (same batch instance)
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, null, ENCOUNTER_TYPES, PATIENT_STATUSES, null, null);
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, null, List.of(TestConstants.MALARIA), PATIENT_STATUSES, null, null);

        //then - exactly one repository read backs both calls
        verify(patientStatusRepository, times(1))
                .findByMemberIdAndIsActiveTrueAndIsDeletedFalseOrderByUpdatedAtDesc(TestConstants.MEMBER_ID);
        Assertions.assertTrue(batch.isLoaded());
        assertEquals(Constants.RECOVERED, existing.getPatientStatus());
    }

    @Test
    void flush_onABatchThatWasNeverLoaded_doesNothing() {
        //given - the assessment type never called closePatientStatus/savePatientStatus, so the
        // batch was constructed but never backed by a repository read.
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID);

        //when
        patientStatusService.flush(batch);

        //then - no load, no save: zero patient_status queries, same as before this change
        verify(patientStatusRepository, never()).findByMemberIdAndIsActiveTrueAndIsDeletedFalseOrderByUpdatedAtDesc(any());
        verify(patientStatusRepository, never()).saveAll(any());
    }

    @Test
    void flush_savesOnlyTheDirtyRows() {
        //given
        PatientStatus dirty = buildPatientStatus(TestConstants.ONE, TestConstants.ICCM);
        PatientStatus untouched = buildPatientStatus(TestConstants.TWO, TestConstants.ICCM);
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID, List.of(dirty, untouched));
        batch.markDirty(dirty);

        //when
        patientStatusService.flush(batch);

        //then
        ArgumentCaptor<Collection<PatientStatus>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(patientStatusRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        Assertions.assertTrue(captor.getValue().contains(dirty));
        Assertions.assertFalse(captor.getValue().contains(untouched));
    }

    @Test
    void flush_withNothingDirty_doesNotCallSaveAll() {
        //given
        PatientStatusBatch batch = new PatientStatusBatch(TestConstants.MEMBER_ID, new ArrayList<>());

        //when
        patientStatusService.flush(batch);

        //then
        verify(patientStatusRepository, never()).saveAll(any());
    }

    @Test
    void closePatientStatus_recoversEveryRowInOneSaveAll() {
        //given
        PatientStatus first = buildPatientStatus(TestConstants.ONE, TestConstants.ICCM);
        PatientStatus second = buildPatientStatus(TestConstants.TWO, TestConstants.ICCM);
        second.setReferredReasons(new ArrayList<>(List.of(TestConstants.MALARIA)));

        //when
        when(patientStatusRepository.findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(
                TestConstants.MEMBER_ID, ENCOUNTER_TYPES, PATIENT_STATUSES)).thenReturn(List.of(first, second));

        //then
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, TestConstants.TWO, ENCOUNTER_TYPES,
                PATIENT_STATUSES, null, null);

        ArgumentCaptor<List<PatientStatus>> captor = ArgumentCaptor.forClass(List.class);
        verify(patientStatusRepository).saveAll(captor.capture());
        verify(patientStatusRepository, never()).save(any());
        Assertions.assertEquals(2, captor.getValue().size());
        Assertions.assertTrue(captor.getValue().stream().allMatch(patientStatus ->
                Constants.RECOVERED.equals(patientStatus.getPatientStatus())
                        && patientStatus.getReferredReasons().isEmpty()
                        && TestConstants.TWO.equals(patientStatus.getUpdatedBy())));
    }

    @Test
    void closePatientStatus_savesOnlyTheEncounterNameMatchesNotTheWholeFetch() {
        //given
        PatientStatus matching = buildPatientStatus(TestConstants.ONE, TestConstants.ICCM);
        matching.setEncounterName(TestConstants.ICCM);
        PatientStatus other = buildPatientStatus(TestConstants.TWO, TestConstants.ICCM);
        other.setEncounterName(TestConstants.MALARIA);

        //when
        when(patientStatusRepository.findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(
                TestConstants.MEMBER_ID, ENCOUNTER_TYPES, PATIENT_STATUSES)).thenReturn(List.of(matching, other));

        //then
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, null, ENCOUNTER_TYPES, PATIENT_STATUSES,
                TestConstants.ICCM, null);

        // saveAll must receive the filtered list, not everything the finder returned
        ArgumentCaptor<List<PatientStatus>> captor = ArgumentCaptor.forClass(List.class);
        verify(patientStatusRepository).saveAll(captor.capture());
        verify(patientStatusRepository, never()).save(any());
        Assertions.assertEquals(List.of(TestConstants.ONE),
                captor.getValue().stream().map(PatientStatus::getId).toList());
        Assertions.assertEquals(Constants.RECOVERED, matching.getPatientStatus());
        Assertions.assertNotEquals(Constants.RECOVERED, other.getPatientStatus());
    }

    @Test
    void closePatientStatus_stillCallsSaveAllWhenNothingMatches() {
        //when
        when(patientStatusRepository.findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(
                TestConstants.MEMBER_ID, ENCOUNTER_TYPES, PATIENT_STATUSES)).thenReturn(List.of());

        //then
        patientStatusService.closePatientStatus(TestConstants.MEMBER_ID, TestConstants.TWO, ENCOUNTER_TYPES,
                PATIENT_STATUSES, null, null);

        verify(patientStatusRepository).saveAll(anyList());
        verify(patientStatusRepository, never()).save(any());
    }

    private PatientStatus buildPatientStatus(Long id, String encounterType) {
        PatientStatus patientStatus = new PatientStatus();
        patientStatus.setId(id);
        patientStatus.setMemberId(TestConstants.MEMBER_ID);
        patientStatus.setPatientId(TestConstants.STRING_ONE);
        patientStatus.setEncounterType(encounterType);
        patientStatus.setPatientStatus(TestConstants.ON_TREATMENT);
        return patientStatus;
    }
}

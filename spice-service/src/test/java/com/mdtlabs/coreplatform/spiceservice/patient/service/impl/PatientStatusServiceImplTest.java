package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientStatus;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientStatusRepository;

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

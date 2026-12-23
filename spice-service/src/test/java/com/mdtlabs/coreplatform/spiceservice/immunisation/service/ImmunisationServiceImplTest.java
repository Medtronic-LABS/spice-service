package com.mdtlabs.coreplatform.spiceservice.immunisation.service;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;

import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.immunisation.repository.ImmunisationRepository;
import com.mdtlabs.coreplatform.spiceservice.immunisation.service.impl.ImmunisationServiceImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * Tests for {@link ImmunisationServiceImpl}.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ImmunisationServiceImplTest {

    @InjectMocks
    private ImmunisationServiceImpl immunisationService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private ImmunisationRepository immunisationRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @BeforeEach
    void setUp() {
        TestDataProvider.init();
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @Test
    void createOrUpdateImmunisation() {
        ImmunisationRequestDTO requestDTO = new ImmunisationRequestDTO();
        Map<String, String> expected = Map.of("id", "1");
        when(fhirServiceApiInterface.createOrUpdateImmunisation(any(), any(), any(), eq(requestDTO)))
                .thenReturn(expected);

        assertSame(expected, immunisationService.createOrUpdateImmunisation(requestDTO));
    }

    @Test
    void getImmunisationMapsPatientDataOntoMeta() {
        Date vaccinatedDate = new Date();
        ImmunisationDTO patientDose = immunisation("BCG", "WEEK", 0);
        patientDose.setId("imm-1");
        patientDose.setStatus("Vaccinated");
        patientDose.setVaccinatedDate(vaccinatedDate);
        patientDose.setReason("reason");

        ImmunisationDTO bcgMeta = immunisation("BCG", "WEEK", 0);
        ImmunisationDTO pentaMeta = immunisation("Penta", "WEEK", 6);
        pentaMeta.setId("stale-id");

        Calendar birth = Calendar.getInstance();
        birth.set(2026, Calendar.JANUARY, 1, 0, 0, 0);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setBirthDate(birth.getTime());

        when(fhirServiceApiInterface.getImmunisation(any(), any(), any(), eq(requestDTO)))
                .thenReturn(List.of(patientDose));
        when(immunisationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(List.of());
        when(modelMapper.map(any(), any(Type.class))).thenReturn(new ArrayList<>(List.of(bcgMeta, pentaMeta)));

        List<ImmunisationDTO> result = immunisationService.getImmunisation(requestDTO);

        assertEquals(2, result.size());
        assertEquals("imm-1", result.get(0).getId());
        assertEquals("Vaccinated", result.get(0).getStatus());
        assertEquals(vaccinatedDate, result.get(0).getVaccinatedDate());
        assertEquals("reason", result.get(0).getReason());

        assertNull(result.get(1).getId());
        Calendar expected = (Calendar) birth.clone();
        expected.add(Calendar.WEEK_OF_YEAR, 6);
        assertEquals(expected.getTime(), result.get(1).getScheduledDate());
    }

    @Test
    void getImmunisationSummary() {
        RequestDTO requestDTO = new RequestDTO();
        ImmunisationSummaryDTO summaryDTO = new ImmunisationSummaryDTO();
        when(fhirServiceApiInterface.getImmunisationSummary(any(), any(), any(), eq(requestDTO)))
                .thenReturn(summaryDTO);

        assertSame(summaryDTO, immunisationService.getImmunisationSummary(requestDTO));
    }

    @Test
    void createImmunisationSummaryClosesOldAndCreatesNextFollowUp() {
        ImmunisationSummaryDTO summaryDTO = summary(new Date());
        CallRegister openFollowUp = new CallRegister();
        openFollowUp.setIsCompleted(Boolean.FALSE);
        Map<String, String> expected = Map.of("id", "1");
        when(fhirServiceApiInterface.createImmunisationSummary(any(), any(), any(), eq(summaryDTO)))
                .thenReturn(expected);
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                "member-1", List.of(Constants.IMMUNISATION), List.of(AppointmentType.MEDICAL_REVIEW), Boolean.FALSE))
                .thenReturn(List.of(openFollowUp));

        assertSame(expected, immunisationService.createImmunisationSummary(summaryDTO));

        assertTrue(openFollowUp.getIsCompleted());
        assertEquals(InteractionMode.MEDICAL_REVIEW, openFollowUp.getLastInteractionMode());
        verify(callRegisterRepository).saveAll(List.of(openFollowUp));
        ArgumentCaptor<FollowUpDTO> captor = ArgumentCaptor.forClass(FollowUpDTO.class);
        verify(followUpService).createFollowUp(captor.capture());
        FollowUpDTO followUp = captor.getValue();
        assertEquals("member-1", followUp.getMemberId());
        assertEquals(Constants.IMMUNISATION, followUp.getEncounterType());
        assertEquals(AppointmentType.MEDICAL_REVIEW, followUp.getType());
        assertEquals(summaryDTO.getNextVaccinationDate(), followUp.getNextVisitDate());
    }

    @Test
    void createImmunisationSummaryWithoutNextDateOnlyClosesFollowUps() {
        ImmunisationSummaryDTO summaryDTO = summary(null);
        when(fhirServiceApiInterface.createImmunisationSummary(any(), any(), any(), eq(summaryDTO)))
                .thenReturn(Map.of("id", "1"));
        when(callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                any(), anyList(), anyList(), any())).thenReturn(new ArrayList<>());

        immunisationService.createImmunisationSummary(summaryDTO);

        verify(callRegisterRepository).saveAll(anyList());
        verify(followUpService, never()).createFollowUp(any());
    }

    @Test
    void createImmunisationSummaryWithNoFhirResponseSkipsFollowUps() {
        ImmunisationSummaryDTO summaryDTO = summary(new Date());
        when(fhirServiceApiInterface.createImmunisationSummary(any(), any(), any(), eq(summaryDTO)))
                .thenReturn(null);

        assertNull(immunisationService.createImmunisationSummary(summaryDTO));

        verify(callRegisterRepository, never()).saveAll(anyList());
        verify(followUpService, never()).createFollowUp(any());
    }

    private static ImmunisationDTO immunisation(String vaccineName, String type, int value) {
        ImmunisationDTO dto = new ImmunisationDTO();
        dto.setVaccineName(vaccineName);
        dto.setType(type);
        dto.setValue(value);
        return dto;
    }

    private static ImmunisationSummaryDTO summary(Date nextVaccinationDate) {
        ImmunisationSummaryDTO summaryDTO = new ImmunisationSummaryDTO();
        summaryDTO.setMemberId("member-1");
        summaryDTO.setPatientId("patient-1");
        summaryDTO.setNextVaccinationDate(nextVaccinationDate);
        summaryDTO.setProvenance(new ProvenanceDTO());
        return summaryDTO;
    }
}

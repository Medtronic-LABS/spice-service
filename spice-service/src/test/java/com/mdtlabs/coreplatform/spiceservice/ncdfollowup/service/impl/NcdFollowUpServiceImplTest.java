package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewCreateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpReviewResultDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientVisitDTO;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.MedicalReviewService;
import com.mdtlabs.coreplatform.spiceservice.patientvisit.service.PatientVisitService;
import com.mdtlabs.coreplatform.spiceservice.registration.service.RegistrationService;

@ExtendWith(MockitoExtension.class)
class NcdFollowUpServiceImplTest {

    @InjectMocks
    private NcdFollowUpServiceImpl ncdFollowUpService;

    @Mock
    private RegistrationService registrationService;

    @Mock
    private PatientVisitService patientVisitService;

    @Mock
    private MedicalReviewService medicalReviewService;

    private EnrollmentResponseDTO mockRegistration() {
        EnrollmentResponseDTO patientResponse = new EnrollmentResponseDTO();
        patientResponse.setMemberId("member-1");
        // id is the reliable Patient FHIR reference; patientId is deliberately given a
        // different, stale-looking value here to prove it is no longer used for wiring
        // patientReference on the visit/medical-review calls (see registration/service
        // impl, where patientId can echo an unrelated client-supplied value).
        patientResponse.setId("patient-fhir-1");
        patientResponse.setPatientId("stale-patient-id");
        Mockito.when(registrationService.registerPatientAndMember(Mockito.any(), Mockito.isNull()))
                .thenReturn(patientResponse);
        return patientResponse;
    }

    private void mockVisitAndReview(String visitEncounterId, String reviewEncounterId) {
        Map<String, Object> visitResponse = new HashMap<>();
        visitResponse.put("encounterReference", visitEncounterId);
        Mockito.when(patientVisitService.createPatientVisit(Mockito.any())).thenReturn(visitResponse);

        Map<String, Object> reviewResponse = new HashMap<>();
        reviewResponse.put("encounterReference", reviewEncounterId);
        reviewResponse.put("labTest", List.of("lab-1"));
        reviewResponse.put("prescription", List.of("rx-1"));
        Mockito.when(medicalReviewService.createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class))).thenReturn(reviewResponse);
    }

    @Test
    void createNcdFollowUp_whenNewPatient_setsCreatedStatusAndResolvesEncounterIds() {
        //given
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        //then
        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);
        Assertions.assertEquals("member-1", response.getId());
        Assertions.assertEquals("patient-fhir-1", response.getPatientId());
        Assertions.assertEquals("created", response.getStatus());
        Assertions.assertEquals(1, response.getMedicalReviews().size());
        Assertions.assertEquals("visit-shell-1", response.getMedicalReviews().get(0).getVisitEncounterId());
        Assertions.assertEquals("ncd-review-1", response.getMedicalReviews().get(0).getMedicalReviewEncounterId());
        Assertions.assertNull(response.getMedicalReviews().get(0).getError());
    }

    @Test
    void createNcdFollowUp_whenExistingMemberIdOnId_setsEnrolledStatus() {
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId("existing-member-1");
        patient.setMemberId(null);
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);
        Assertions.assertEquals("enrolled", response.getStatus());
    }

    @Test
    void createNcdFollowUp_whenExistingMemberIdOnly_copiesOntoIdAndSetsEnrolledStatus() {
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        patient.setMemberId("existing-member-1");
        patient.setPatientId(null);
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);

        Assertions.assertEquals("enrolled", response.getStatus());
        ArgumentCaptor<EnrollmentRequestDTO> registerCaptor = ArgumentCaptor.forClass(EnrollmentRequestDTO.class);
        Mockito.verify(registrationService).registerPatientAndMember(registerCaptor.capture(), Mockito.isNull());
        Assertions.assertEquals("existing-member-1", registerCaptor.getValue().getId());
        Assertions.assertEquals("existing-member-1", registerCaptor.getValue().getMemberId());
    }

    @Test
    void createNcdFollowUp_whenOnlyPatientIdSet_doesNotTreatAsEnroll() {
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        patient.setMemberId(null);
        patient.setPatientId("patient-fhir-only");
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);
        Assertions.assertEquals("created", response.getStatus());
    }

    @Test
    void createNcdFollowUp_resolvesIdentityInternally_andClearsConfirmDiagnosis() {
        //given
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        patient.setBioMetrics(new BioMetricsDTO());
        patient.getBioMetrics().setIsPregnant(Boolean.TRUE);
        MedicalReviewCreateDTO medicalReview = new MedicalReviewCreateDTO();
        medicalReview.setMemberReference("client-supplied-member");
        medicalReview.setPatientReference("client-supplied-patient");
        medicalReview.setEncounterReference("client-supplied-encounter");
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(medicalReview));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        //then
        ncdFollowUpService.createNcdFollowUp(request);

        ArgumentCaptor<PatientVisitDTO> visitCaptor = ArgumentCaptor.forClass(PatientVisitDTO.class);
        Mockito.verify(patientVisitService).createPatientVisit(visitCaptor.capture());
        Assertions.assertEquals("member-1", visitCaptor.getValue().getMemberReference());
        Assertions.assertEquals("patient-fhir-1", visitCaptor.getValue().getPatientReference());

        ArgumentCaptor<MedicalReviewCreateDTO> reviewCaptor = ArgumentCaptor.forClass(MedicalReviewCreateDTO.class);
        Mockito.verify(medicalReviewService).createMedicalReview(reviewCaptor.capture());
        MedicalReviewCreateDTO capturedReview = reviewCaptor.getValue();
        Assertions.assertEquals("member-1", capturedReview.getMemberReference());
        Assertions.assertEquals("patient-fhir-1", capturedReview.getPatientReference());
        Assertions.assertEquals("visit-shell-1", capturedReview.getEncounterReference());
        Assertions.assertNull(capturedReview.getConfirmDiagnosis());
        Assertions.assertEquals(Boolean.TRUE, capturedReview.getIsPregnant());
    }

    @Test
    void createNcdFollowUp_whenMedicalReviewsEmpty_registersPatientWithoutReviews() {
        //given
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(TestDataProvider.getEnrollmentRequestDto());
        request.setMedicalReviews(List.of());
        mockRegistration();

        //when
        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);

        //then
        Assertions.assertEquals("member-1", response.getId());
        Assertions.assertEquals("patient-fhir-1", response.getPatientId());
        Assertions.assertEquals("created", response.getStatus());
        Assertions.assertTrue(response.getMedicalReviews().isEmpty());
        Mockito.verify(patientVisitService, Mockito.never()).createPatientVisit(Mockito.any());
        Mockito.verify(medicalReviewService, Mockito.never())
                .createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class));
    }

    @Test
    void createNcdFollowUp_whenMedicalReviewsMissing_registersPatientWithoutReviews() {
        //given
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(TestDataProvider.getEnrollmentRequestDto());
        mockRegistration();

        //when
        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);

        //then
        Assertions.assertEquals("member-1", response.getId());
        Assertions.assertEquals("patient-fhir-1", response.getPatientId());
        Assertions.assertTrue(response.getMedicalReviews().isEmpty());
    }

    @Test
    void createNcdFollowUp_whenMedicalReviewsExceedCap_throwsValidation() {
        //given
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(TestDataProvider.getEnrollmentRequestDto());
        request.setMedicalReviews(Collections.nCopies(101, new MedicalReviewCreateDTO()));

        //then
        Assertions.assertThrows(Validation.class, () -> ncdFollowUpService.createNcdFollowUp(request));
    }

    @Test
    void createNcdFollowUp_whenMedicalReviewsAtCap_processesAllReviews() {
        //given
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(Collections.nCopies(100, new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        //when
        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);

        //then
        Assertions.assertEquals(100, response.getMedicalReviews().size());
        Assertions.assertTrue(response.getMedicalReviews().stream()
                .allMatch(review -> "visit-shell-1".equals(review.getVisitEncounterId())
                        && "ncd-review-1".equals(review.getMedicalReviewEncounterId())));
        Mockito.verify(patientVisitService, Mockito.times(100)).createPatientVisit(Mockito.any());
        Mockito.verify(medicalReviewService, Mockito.times(100))
                .createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class));
    }

    @Test
    void createNcdFollowUp_whenLaterReviewFails_returnsPatientIdsAndContinuesRemainingEntries() {
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(),
                new MedicalReviewCreateDTO()));
        mockRegistration();

        Map<String, Object> visitOne = Map.of("encounterReference", "visit-shell-1");
        Map<String, Object> visitTwo = Map.of("encounterReference", "visit-shell-2");
        Map<String, Object> visitThree = Map.of("encounterReference", "visit-shell-3");
        Mockito.when(patientVisitService.createPatientVisit(Mockito.any()))
                .thenReturn(visitOne)
                .thenReturn(visitTwo)
                .thenReturn(visitThree);

        Map<String, Object> reviewResponse = new HashMap<>();
        reviewResponse.put("encounterReference", "ncd-review-ok");
        reviewResponse.put("labTest", List.of("lab-1"));
        reviewResponse.put("prescription", List.of("rx-1"));
        Mockito.when(medicalReviewService.createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class)))
                .thenReturn(reviewResponse)
                .thenThrow(new RuntimeException("review failed"))
                .thenReturn(reviewResponse);

        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);

        Assertions.assertEquals("member-1", response.getId());
        Assertions.assertEquals("patient-fhir-1", response.getPatientId());
        Assertions.assertEquals("created", response.getStatus());
        Assertions.assertEquals(3, response.getMedicalReviews().size());

        NcdFollowUpReviewResultDTO first = response.getMedicalReviews().get(0);
        Assertions.assertEquals("visit-shell-1", first.getVisitEncounterId());
        Assertions.assertEquals("ncd-review-ok", first.getMedicalReviewEncounterId());
        Assertions.assertNull(first.getError());

        NcdFollowUpReviewResultDTO failed = response.getMedicalReviews().get(1);
        Assertions.assertEquals("visit-shell-2", failed.getVisitEncounterId());
        Assertions.assertNull(failed.getMedicalReviewEncounterId());
        Assertions.assertEquals("review failed", failed.getError());

        NcdFollowUpReviewResultDTO third = response.getMedicalReviews().get(2);
        Assertions.assertEquals("visit-shell-3", third.getVisitEncounterId());
        Assertions.assertEquals("ncd-review-ok", third.getMedicalReviewEncounterId());
        Assertions.assertNull(third.getError());
        Mockito.verify(patientVisitService, Mockito.times(3)).createPatientVisit(Mockito.any());
        Mockito.verify(medicalReviewService, Mockito.times(3))
                .createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class));
    }

    @Test
    void createNcdFollowUp_whenVisitCreateFails_continuesRemainingEntries() {
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO()));
        mockRegistration();

        Map<String, Object> visitTwo = new HashMap<>();
        visitTwo.put("encounterReference", "visit-shell-2");
        Mockito.when(patientVisitService.createPatientVisit(Mockito.any()))
                .thenThrow(new RuntimeException())
                .thenReturn(visitTwo);

        Map<String, Object> reviewResponse = new HashMap<>();
        reviewResponse.put("encounterReference", "ncd-review-2");
        reviewResponse.put("labTest", List.of("lab-1"));
        reviewResponse.put("prescription", List.of("rx-1"));
        Mockito.when(medicalReviewService.createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class)))
                .thenReturn(reviewResponse);

        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);

        Assertions.assertEquals("member-1", response.getId());
        Assertions.assertEquals("patient-fhir-1", response.getPatientId());
        Assertions.assertEquals(2, response.getMedicalReviews().size());
        Assertions.assertEquals("RuntimeException", response.getMedicalReviews().get(0).getError());
        Assertions.assertNull(response.getMedicalReviews().get(0).getVisitEncounterId());
        Assertions.assertEquals("visit-shell-2", response.getMedicalReviews().get(1).getVisitEncounterId());
        Assertions.assertEquals("ncd-review-2", response.getMedicalReviews().get(1).getMedicalReviewEncounterId());
        Assertions.assertNull(response.getMedicalReviews().get(1).getError());
        Mockito.verify(medicalReviewService, Mockito.times(1))
                .createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class));
    }

    @Test
    void createNcdFollowUp_whenCalledAcrossMultipleBatches_reusesReturnedIdAndAppendsReviews() {
        //given: first call enrolls a new patient with a batch of 20 reviews
        EnrollmentRequestDTO firstBatchPatient = TestDataProvider.getEnrollmentRequestDto();
        firstBatchPatient.setId(null);
        firstBatchPatient.setMemberId(null);
        NcdFollowUpRequestDTO firstRequest = new NcdFollowUpRequestDTO();
        firstRequest.setPatient(firstBatchPatient);
        firstRequest.setMedicalReviews(Collections.nCopies(20, new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        //then: first batch creates the patient and returns its ids
        NcdFollowUpResponseDTO firstResponse = ncdFollowUpService.createNcdFollowUp(firstRequest);
        Assertions.assertEquals("created", firstResponse.getStatus());
        Assertions.assertEquals(20, firstResponse.getMedicalReviews().size());
        String returnedMemberId = firstResponse.getId();
        String returnedPatientId = firstResponse.getPatientId();

        //given: second call reuses the returned member id for another batch of 20 reviews
        EnrollmentRequestDTO secondBatchPatient = TestDataProvider.getEnrollmentRequestDto();
        secondBatchPatient.setId(null);
        secondBatchPatient.setMemberId(returnedMemberId);
        NcdFollowUpRequestDTO secondRequest = new NcdFollowUpRequestDTO();
        secondRequest.setPatient(secondBatchPatient);
        secondRequest.setMedicalReviews(Collections.nCopies(20, new MedicalReviewCreateDTO()));

        //then: the same patient is treated as already enrolled and the batch is appended
        NcdFollowUpResponseDTO secondResponse = ncdFollowUpService.createNcdFollowUp(secondRequest);
        Assertions.assertEquals("enrolled", secondResponse.getStatus());
        Assertions.assertEquals(returnedMemberId, secondResponse.getId());
        Assertions.assertEquals(returnedPatientId, secondResponse.getPatientId());
        Assertions.assertEquals(20, secondResponse.getMedicalReviews().size());
        secondResponse.getMedicalReviews().forEach(result -> Assertions.assertNull(result.getError()));

        Mockito.verify(registrationService, Mockito.times(2))
                .registerPatientAndMember(Mockito.any(), Mockito.isNull());
        Mockito.verify(medicalReviewService, Mockito.times(40))
                .createMedicalReview(Mockito.any(MedicalReviewCreateDTO.class));
    }

    @Test
    void createNcdFollowUp_whenRegistrationFails_doesNotSwallowException() {
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId(null);
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO()));
        Mockito.when(registrationService.registerPatientAndMember(Mockito.any(), Mockito.isNull()))
                .thenThrow(new RuntimeException("register failed"));

        RuntimeException exception = Assertions.assertThrows(RuntimeException.class,
                () -> ncdFollowUpService.createNcdFollowUp(request));
        Assertions.assertEquals("register failed", exception.getMessage());
        Mockito.verify(patientVisitService, Mockito.never()).createPatientVisit(Mockito.any());
    }

}

package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.impl;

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
    }

    @Test
    void createNcdFollowUp_whenExistingMemberId_setsEnrolledStatus() {
        //given
        EnrollmentRequestDTO patient = TestDataProvider.getEnrollmentRequestDto();
        patient.setId("existing-member-1");
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(patient);
        request.setMedicalReviews(List.of(new MedicalReviewCreateDTO()));
        mockRegistration();
        mockVisitAndReview("visit-shell-1", "ncd-review-1");

        //then
        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);
        Assertions.assertEquals("enrolled", response.getStatus());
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
    void createNcdFollowUp_whenMedicalReviewsEmpty_throwsValidation() {
        //given
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(TestDataProvider.getEnrollmentRequestDto());
        request.setMedicalReviews(List.of());

        //then
        Validation exception = Assertions.assertThrows(Validation.class,
                () -> ncdFollowUpService.createNcdFollowUp(request));
        Assertions.assertEquals(1013, exception.getCode());
    }

    @Test
    void createNcdFollowUp_whenMedicalReviewsExceedCap_throwsValidation() {
        //given
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        request.setPatient(TestDataProvider.getEnrollmentRequestDto());
        request.setMedicalReviews(List.of(
                new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(),
                new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(),
                new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO(),
                new MedicalReviewCreateDTO(), new MedicalReviewCreateDTO()));

        //then
        Assertions.assertThrows(Validation.class, () -> ncdFollowUpService.createNcdFollowUp(request));
    }

}

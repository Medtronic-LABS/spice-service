package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewCreateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpReviewResultDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientVisitDTO;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.MedicalReviewService;
import com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.NcdFollowUpService;
import com.mdtlabs.coreplatform.spiceservice.patientvisit.service.PatientVisitService;
import com.mdtlabs.coreplatform.spiceservice.registration.service.RegistrationService;

/**
 * <p>
 * Orchestrates the existing register, visit-create and medical-review-create
 * services behind one call. It does not duplicate their logic and does not
 * change the contract of {@code /patient/register}, {@code /patientvisit/create}
 * or {@code /medical-review/create}, which remain available as-is.
 * </p>
 * <p>
 * This is not atomic: the patient is committed by the register step before any
 * {@code medicalReviews[]} entry is processed, so a failure partway through the
 * array leaves the patient (and any prior entries) already created. Callers can
 * retry a failed entry with the existing {@code /patientvisit/create} +
 * {@code /medical-review/create} endpoints using the returned {@code id}/{@code patientId}.
 * </p>
 */
@Service
public class NcdFollowUpServiceImpl implements NcdFollowUpService {

    private static final int MAX_MEDICAL_REVIEWS = 10;
    private static final String STATUS_CREATED = "created";
    private static final String STATUS_ENROLLED = "enrolled";
    private static final String KEY_ENCOUNTER_REFERENCE = "encounterReference";
    private static final String KEY_LAB_TEST = "labTest";
    private static final String KEY_PRESCRIPTION = "prescription";

    private final RegistrationService registrationService;
    private final PatientVisitService patientVisitService;
    private final MedicalReviewService medicalReviewService;

    public NcdFollowUpServiceImpl(RegistrationService registrationService, PatientVisitService patientVisitService,
            MedicalReviewService medicalReviewService) {
        this.registrationService = registrationService;
        this.patientVisitService = patientVisitService;
        this.medicalReviewService = medicalReviewService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public NcdFollowUpResponseDTO createNcdFollowUp(NcdFollowUpRequestDTO request) {
        List<MedicalReviewCreateDTO> medicalReviews = request.getMedicalReviews();
        if (Objects.isNull(medicalReviews) || medicalReviews.isEmpty() || medicalReviews.size() > MAX_MEDICAL_REVIEWS) {
            throw new Validation(1013);
        }

        EnrollmentRequestDTO patientRequest = request.getPatient();
        boolean isEnroll = Objects.nonNull(patientRequest.getId());
        EnrollmentResponseDTO patientResponse = registrationService.registerPatientAndMember(patientRequest, null);

        NcdFollowUpResponseDTO response = new NcdFollowUpResponseDTO();
        response.setId(patientResponse.getMemberId());
        response.setPatientId(patientResponse.getId());
        response.setStatus(isEnroll ? STATUS_ENROLLED : STATUS_CREATED);

        List<NcdFollowUpReviewResultDTO> results = new ArrayList<>();
        for (MedicalReviewCreateDTO medicalReview : medicalReviews) {
            results.add(createFollowUpVisit(patientRequest, patientResponse, medicalReview));
        }
        response.setMedicalReviews(results);
        return response;
    }

    /**
     * Creates the visit shell for one {@code medicalReviews[]} entry, then the
     * medical review against it, resolving the patient/member/visit identity
     * internally instead of requiring it as input.
     *
     * @param patientRequest  the request's {@code patient} object, for fields (e.g. pregnancy) not on the response.
     * @param patientResponse the resolved registration/enrollment response.
     * @param medicalReview   one {@code medicalReviews[]} entry.
     * @return the created visit/review references and per-section results.
     */
    private NcdFollowUpReviewResultDTO createFollowUpVisit(EnrollmentRequestDTO patientRequest,
            EnrollmentResponseDTO patientResponse, MedicalReviewCreateDTO medicalReview) {
        PatientVisitDTO patientVisit = new PatientVisitDTO();
        patientVisit.setMemberReference(patientResponse.getMemberId());
        patientVisit.setPatientReference(patientResponse.getId());
        patientVisit.setProvenance(medicalReview.getProvenance());
        Map<String, Object> visitResponse = patientVisitService.createPatientVisit(patientVisit);

        medicalReview.setMemberReference(patientResponse.getMemberId());
        medicalReview.setPatientReference(patientResponse.getId());
        medicalReview.setEncounterReference((String) visitResponse.get(KEY_ENCOUNTER_REFERENCE));
        // NCD diagnosis subtypes are set once via patient.patientDiagnosisStatus at registration;
        // this endpoint does not re-run the standalone confirm-diagnosis update.
        medicalReview.setConfirmDiagnosis(null);
        if (Objects.nonNull(patientRequest.getBioMetrics())) {
            medicalReview.setIsPregnant(patientRequest.getBioMetrics().getIsPregnant());
        }

        Map<String, Object> reviewResponse = medicalReviewService.createMedicalReview(medicalReview);

        NcdFollowUpReviewResultDTO result = new NcdFollowUpReviewResultDTO();
        result.setVisitEncounterId((String) visitResponse.get(KEY_ENCOUNTER_REFERENCE));
        result.setMedicalReviewEncounterId((String) reviewResponse.get(KEY_ENCOUNTER_REFERENCE));
        result.setLabTest(reviewResponse.get(KEY_LAB_TEST));
        result.setPrescription(reviewResponse.get(KEY_PRESCRIPTION));
        return result;
    }

}

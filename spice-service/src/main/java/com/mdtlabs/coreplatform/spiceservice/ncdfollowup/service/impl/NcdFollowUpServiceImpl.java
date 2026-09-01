package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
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
 * services behind one call, with medical reviews optional. It does not duplicate
 * their logic or change the contract of {@code /patient/register},
 * {@code /patientvisit/create}
 * or {@code /medical-review/create}, which remain available as-is.
 * </p>
 * <p>
 * This is not atomic: the patient is committed by the register step before any
 * {@code medicalReviews[]} entry is processed. A visit/review failure does not
 * roll back the patient or earlier successful entries; remaining entries are
 * still attempted. The returned body always includes {@code id}/{@code patientId}
 * after a successful register, with {@code error} on any failed entry so callers
 * can retry via {@code /patientvisit/create} + {@code /medical-review/create}.
 * </p>
 */
@Service
public class NcdFollowUpServiceImpl implements NcdFollowUpService {

    private static final int MAX_MEDICAL_REVIEWS = 100;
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
        if (Objects.nonNull(medicalReviews) && medicalReviews.size() > MAX_MEDICAL_REVIEWS) {
            throw new Validation(1013);
        }
        if (Objects.isNull(medicalReviews)) {
            medicalReviews = Collections.emptyList();
        }

        EnrollmentRequestDTO patientRequest = request.getPatient();
        copyMemberIdOntoEnrollKey(patientRequest);
        boolean isEnroll = Objects.nonNull(patientRequest.getId());
        EnrollmentResponseDTO patientResponse = registrationService.registerPatientAndMember(patientRequest, null);

        NcdFollowUpResponseDTO response = new NcdFollowUpResponseDTO();
        response.setId(patientResponse.getMemberId());
        response.setPatientId(patientResponse.getId());
        response.setStatus(isEnroll ? STATUS_ENROLLED : STATUS_CREATED);

        List<NcdFollowUpReviewResultDTO> results = new ArrayList<>();
        for (int index = 0; index < medicalReviews.size(); index++) {
            results.add(createFollowUpVisit(patientRequest, patientResponse, medicalReviews.get(index), index));
        }
        response.setMedicalReviews(results);
        return response;
    }

    /**
     * {@code registerPatientAndMember} looks up an existing RelatedPerson via
     * {@code EnrollmentRequestDTO.id} (fhir-mapper {@code createMember}), not
     * {@code memberId}. {@code memberId} is the same RelatedPerson fhirId and is
     * written during that flow; copy it onto {@code id} when callers set only
     * {@code memberId} so status {@code enrolled} matches the enroll path.
     */
    private static void copyMemberIdOntoEnrollKey(EnrollmentRequestDTO patientRequest) {
        if (Objects.isNull(patientRequest.getId()) && Objects.nonNull(patientRequest.getMemberId())) {
            patientRequest.setId(patientRequest.getMemberId());
        }
    }

    /**
     * Creates the visit shell for one {@code medicalReviews[]} entry, then the
     * medical review against it, resolving the patient/member/visit identity
     * internally instead of requiring it as input. Visit/review failures are
     * captured on the result so later entries can still be attempted.
     *
     * @param patientRequest  the request's {@code patient} object, for fields (e.g. pregnancy) not on the response.
     * @param patientResponse the resolved registration/enrollment response.
     * @param medicalReview   one {@code medicalReviews[]} entry.
     * @param index           zero-based index of this entry in the request array.
     * @return the created visit/review references and per-section results, or an {@code error} on failure.
     */
    private NcdFollowUpReviewResultDTO createFollowUpVisit(EnrollmentRequestDTO patientRequest,
            EnrollmentResponseDTO patientResponse, MedicalReviewCreateDTO medicalReview, int index) {
        NcdFollowUpReviewResultDTO result = new NcdFollowUpReviewResultDTO();
        try {
            PatientVisitDTO patientVisit = new PatientVisitDTO();
            patientVisit.setMemberReference(patientResponse.getMemberId());
            patientVisit.setPatientReference(patientResponse.getId());
            patientVisit.setProvenance(medicalReview.getProvenance());
            Map<String, Object> visitResponse = patientVisitService.createPatientVisit(patientVisit);
            result.setVisitEncounterId((String) visitResponse.get(KEY_ENCOUNTER_REFERENCE));

            medicalReview.setMemberReference(patientResponse.getMemberId());
            medicalReview.setPatientReference(patientResponse.getId());
            medicalReview.setEncounterReference((String) visitResponse.get(KEY_ENCOUNTER_REFERENCE));
            // Diagnosis subtypes come from registration only; clear any review payload copy here.
            medicalReview.setConfirmDiagnosis(null);
            if (Objects.nonNull(patientRequest.getBioMetrics())) {
                medicalReview.setIsPregnant(patientRequest.getBioMetrics().getIsPregnant());
            }

            Map<String, Object> reviewResponse = medicalReviewService.createMedicalReview(medicalReview);
            result.setMedicalReviewEncounterId((String) reviewResponse.get(KEY_ENCOUNTER_REFERENCE));
            result.setLabTest(reviewResponse.get(KEY_LAB_TEST));
            result.setPrescription(reviewResponse.get(KEY_PRESCRIPTION));
        } catch (Exception exception) {
            Logger.logError("NCD follow-up medicalReviews[" + index + "] failed after patient "
                    + patientResponse.getId() + "; remaining entries will still be attempted", exception);
            result.setError(reviewErrorMessage(exception));
        }
        return result;
    }

    private static String reviewErrorMessage(Exception exception) {
        String message = exception.getMessage();
        if (Objects.isNull(message) || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }
        return message;
    }

}

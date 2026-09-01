package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.controller;

import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpReviewResultDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.NcdFollowUpService;

/**
 * <p>
 * Combined NCD follow-up API: register/enroll a patient and optionally record
 * one or more follow-up visits in a single call. It orchestrates the existing register,
 * visit-create and medical-review-create services; those endpoints are
 * unchanged and remain available for existing callers.
 * </p>
 * <p>
 * Large follow-up histories should be sent in multiple requests for the same
 * patient rather than as one oversized batch. Once the first call returns the
 * patient/member identifiers, callers can use those identifiers on later calls
 * so the patient is enrolled only once while each request stays small enough
 * to avoid long-running synchronous processing.
 * </p>
 * <p>
 * This orchestration is not atomic. The patient is committed by the register
 * step before any {@code medicalReviews[]} entry is processed, so a later
 * visit/review failure does not roll back the patient or earlier successful
 * entries. Remaining entries are still attempted.
 * </p>
 */
@RestController
@RequestMapping(value = "/patient")
public class NcdFollowUpController {

    private final NcdFollowUpService ncdFollowUpService;

    public NcdFollowUpController(NcdFollowUpService ncdFollowUpService) {
        this.ncdFollowUpService = ncdFollowUpService;
    }

    /**
     * Registers/enrolls the patient and records each optional
     * {@code medicalReviews[]} entry as a visit + medical review against that
     * patient.
     * <p>
     * HTTP contract:
     * </p>
     * <ul>
     * <li>{@code 400} — validation failed before register (for example oversized
     * {@code medicalReviews}). No patient is created; the body
     * has no {@code id}/{@code patientId}. Split large histories across
     * multiple requests for the same patient.</li>
     * <li>{@code 201} — the register/enroll step succeeded. The body always
     * includes {@code id} (member fhirId) and {@code patientId} (Patient
     * fhirId). HTTP 201 is also returned when one or more reviews fail;
     * those entries appear in {@code medicalReviews[]} in request order with
     * {@code error} set (and {@code visitEncounterId} if the visit shell was
     * created). Retry a failed entry with {@code POST /patientvisit/create}
     * and {@code POST /medical-review/create} using the returned
     * {@code id}/{@code patientId}. Full success uses message code 19000;
     * partial review failure uses 19001.</li>
     * <li>{@code 4xx}/{@code 5xx} — the register/enroll step itself failed.
     * No {@code id}/{@code patientId} are returned; the whole call may be
     * retried.</li>
     * </ul>
     *
     * @param request the combined patient + follow-up visit payload.
     * @return 201 with the resolved patient ids, status and per-entry results
     *         when register/enroll succeeded.
     */
    @PostMapping("/ncd-follow-up")
    public SuccessResponse<NcdFollowUpResponseDTO> createNcdFollowUp(@RequestBody NcdFollowUpRequestDTO request) {
        NcdFollowUpResponseDTO response = ncdFollowUpService.createNcdFollowUp(request);
        SuccessCode successCode = hasReviewFailures(response)
                ? SuccessCode.NCD_FOLLOW_UP_PARTIAL
                : SuccessCode.NCD_FOLLOW_UP_CREATED;
        return new SuccessResponse<>(successCode, response, HttpStatus.CREATED);
    }

    private static boolean hasReviewFailures(NcdFollowUpResponseDTO response) {
        if (Objects.isNull(response) || Objects.isNull(response.getMedicalReviews())) {
            return false;
        }
        return response.getMedicalReviews().stream()
                .anyMatch(NcdFollowUpController::isFailedReview);
    }

    private static boolean isFailedReview(NcdFollowUpReviewResultDTO review) {
        return Objects.nonNull(review) && Objects.nonNull(review.getError()) && !review.getError().isBlank();
    }

}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 * Combined request for registering/enrolling a patient and optionally recording
 * one or more NCD follow-up visits in a single call. Orchestrates the existing
 * register, visit-create and medical-review-create flows; it does not
 * replace or change the contract of those endpoints.
 * </p>
 */
@Data
public class NcdFollowUpRequestDTO {

    private EnrollmentRequestDTO patient;

    /**
     * Optional. Each entry is mapped to the existing {@code /medical-review/create} payload.
     * {@code memberReference}, {@code patientReference} and {@code encounterReference}
     * are resolved internally from {@code patient} and the visit created for this
     * entry, so callers do not need to set them.
     */
    private List<MedicalReviewCreateDTO> medicalReviews;

}

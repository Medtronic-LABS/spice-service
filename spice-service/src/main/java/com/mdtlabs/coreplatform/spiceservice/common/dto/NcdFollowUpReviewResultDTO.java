package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * Result of one {@code medicalReviews[]} entry processed by the combined NCD
 * follow-up endpoint. {@code visitEncounterId} and {@code medicalReviewEncounterId}
 * are deliberately separate fields (rather than a single {@code encounterReference})
 * because the visit-shell ({@code medicalreviewvisit}) and the clinical NCD review
 * ({@code ncdmedicalreview}, {@code partOf} the visit) are two distinct FHIR Encounters.
 * </p>
 * <p>
 * Entries are returned in request order. A failed entry has {@code error} set;
 * {@code visitEncounterId} is still populated if the visit shell was created
 * before the failure.
 * </p>
 */
@Data
public class NcdFollowUpReviewResultDTO {

    private String visitEncounterId;

    private String medicalReviewEncounterId;

    private Object labTest;

    private Object prescription;

    /**
     * Failure detail for this entry. {@code null} when the visit and medical
     * review were both created.
     */
    private String error;

}

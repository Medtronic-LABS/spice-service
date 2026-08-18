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
 */
@Data
public class NcdFollowUpReviewResultDTO {

    private String visitEncounterId;

    private String medicalReviewEncounterId;

    private Object labTest;

    private Object prescription;

}

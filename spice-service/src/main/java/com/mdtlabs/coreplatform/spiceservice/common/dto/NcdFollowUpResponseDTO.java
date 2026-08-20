package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 * Response for the combined NCD follow-up endpoint. {@code id} is the
 * member (RelatedPerson) fhirId — the same identifier as {@code patient.id}
 * / {@code patient.memberId} on the request. {@code patientId} is the Patient
 * fhirId from the registration response, not {@code patient.id}.
 * </p>
 * <p>
 * When the register/enroll step succeeds, {@code id} and {@code patientId}
 * are always present so callers can retry a failed {@code medicalReviews[]}
 * entry even if later visit/review steps fail.
 * </p>
 */
@Data
public class NcdFollowUpResponseDTO {

    private String id;

    private String patientId;

    /** {@code "created"} when a new patient was registered, {@code "enrolled"} when an existing member was enrolled. */
    private String status;

    private List<NcdFollowUpReviewResultDTO> medicalReviews;

}

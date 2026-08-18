package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 * Response for the combined NCD follow-up endpoint. {@code id} is the
 * member (RelatedPerson) fhirId and {@code patientId} is the Patient fhirId,
 * matching the meaning of {@code patient.id} on the request.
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

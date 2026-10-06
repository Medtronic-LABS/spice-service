package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * <p>
 * Mobile-facing lab test (investigation) entry for the combined NCD
 * medical-review create flow. Mirrors the field names the mobile app sends
 * (e.g. {@code labTestName}, {@code referredBy}) so the native payload binds
 * without the app having to reshape it. Mapped to the internal
 * {@link LabTestDTO} before the investigation flow is invoked.
 * </p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalReviewLabTestDTO {

    /**
     * FHIR DiagnosticReport id of an investigation that was already saved in an earlier
     * visit and is sent back unchanged; {@code null} for a newly prescribed investigation.
     */
    private String id;

    private Long labTestId;

    private String labTestName;

    private Long referredBy;

    private Boolean isAbnormal;

    private Boolean isReviewed;

    private List<LabTestResultDTO> patientLabTestResults;

}

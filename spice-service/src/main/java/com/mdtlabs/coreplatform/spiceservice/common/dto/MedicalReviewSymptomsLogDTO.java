package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * <p>
 * Mobile-facing symptoms-log entry for the combined NCD medical-review create
 * flow. The {@code symptoms} are mapped onto the assessment's
 * {@code ncdSymptoms} (after resolving each symptom's {@code value} code from
 * the symptom master data) so the existing symptom observation converter
 * persists them per type ({@code Hypertension}/{@code Diabetes}).
 * </p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalReviewSymptomsLogDTO {

    private String compliance;

    private Boolean hasSymptoms;

    private List<SymptomDTO> symptoms;

}

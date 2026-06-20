package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * <p>
 * Mobile-facing prescription wrapper for the combined NCD medical-review create
 * flow. Mirrors the mobile app's {@code prescriptionList} field name (the
 * internal prescription request uses {@code prescriptions}). Mapped to the
 * internal {@link PrescriptionRequestDTO} before the prescription flow is
 * invoked.
 * </p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalReviewPrescriptionDTO {

    private List<PrescriptionDTO> prescriptionList;

}

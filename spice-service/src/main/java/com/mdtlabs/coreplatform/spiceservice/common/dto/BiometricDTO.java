package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * NCD biometric payload (height / weight / BMI) sent separately from {@link BpLogDTO} on mobile;
 * merged into {@code bpLog} before FHIR mapping.
 */
@Data
public class BiometricDTO {

    private Double weight;

    private Double height;

    private Double bmi;
}

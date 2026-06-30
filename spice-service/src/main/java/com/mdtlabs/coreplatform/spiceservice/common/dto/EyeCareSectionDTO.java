package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/**
 * Mobile EYE_CARE assessments send clinical details under {@code assessmentDetails.eye_care},
 * with nested {@code eyeCare} and optional {@code generalInformation}.
 */
@Data
public class EyeCareSectionDTO {

    private EyeCareDTO eyeCare;

    private Map<String, Object> generalInformation;
}

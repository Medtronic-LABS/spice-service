package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * DTO for pregnancy outcome abortion section.
 */
@Data
public class PregnancyOutcomeAbortionDTO {

    private Integer gestationMonthAtAbortion;
    private String typeOfAbortion;
}

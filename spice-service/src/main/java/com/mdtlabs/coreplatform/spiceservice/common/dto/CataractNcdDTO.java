package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * DTO for NCD vitals/logs captured in Cataract assessment.
 * Reuses existing NCD DTOs for maximum compatibility.
 */
@Data
public class CataractNcdDTO {

    private NCDDetails bioMetrics;

    private String bmiCategory;

    private GlucoseLogDTO glucoseLog;

    private BpLogDTO bpLog;
}


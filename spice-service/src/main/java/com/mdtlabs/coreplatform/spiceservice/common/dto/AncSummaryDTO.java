package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for ANC summary (highRiskPregnantWoman, gapsInAnc) used for next-visit summary on mobile.
 */
@Data
public class AncSummaryDTO {

    private List<String> highRiskPregnantWoman;
    private List<String> gapsInAnc;
}

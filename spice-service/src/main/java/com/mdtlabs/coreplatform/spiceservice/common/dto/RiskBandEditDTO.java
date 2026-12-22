package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/** UHIS-3413: the thresholds an admin saves for one risk domain. */
@Data
public class RiskBandEditDTO {
    private Map<String, Object> thresholds;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/** UHIS-3415: the CVD chart an admin saves. */
@Data
public class CvdChartEditDTO {
    private Map<String, Object> chart;
}

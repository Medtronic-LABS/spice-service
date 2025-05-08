package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

@Data
public class HIVScreeningSummaryDTO {

    private String id;

    private Map<String, List<String>> eligibilities;

    private String a1TestResult;

    private String a2TestResult;

    private String a3TestResult;

    private String entryPoint;

}

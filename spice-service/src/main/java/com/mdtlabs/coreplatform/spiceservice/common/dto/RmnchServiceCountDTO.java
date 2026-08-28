package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/**
 * <p>
 * DTO returning the RMNCH (Reproductive, Maternal, Newborn and Child Health) services count
 * for a user within a date range, fetched from the FHIR server so it can be used to validate
 * the SK App Dashboard's count without depending on the Report DB ETL pipeline.
 * </p>
 */
@Data
public class RmnchServiceCountDTO {

    private String userId;

    private String startDate;

    private String endDate;

    private long rmnchServiceCount;

    private Map<String, Long> countByAssessmentType;
}

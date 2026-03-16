package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.Map;

import lombok.Data;

/**
 * DTO for a single item in member assessment history list.
 * Flat structure tagged with householdMemberId, consistent with PregnancyInfo pattern.
 */
@Data
public class AssessmentHistoryItemDTO {

    private String householdMemberId;
    private Date visitDate;
    private String serviceProvided;
    private String referralStatus;
    private String referralReason;
    private String encounterId;
    private Date nextFollowUpDate;
    private boolean isLatestVisit;
    private Map<String, Object> currentStatus;
}

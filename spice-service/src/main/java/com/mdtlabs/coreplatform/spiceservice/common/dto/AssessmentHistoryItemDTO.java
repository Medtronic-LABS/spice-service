package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * DTO for a single item in member assessment history list.
 * Flat structure tagged with householdMemberId, consistent with PregnancyInfo pattern.
 */
@Data
public class AssessmentHistoryItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String householdMemberId;
    private Map<String, String> observations;
    private String practitionerId;
    private String serviceProvidedByName;
    private String serviceProvidedByRole;
    private String facilityName;
    private Date visitDate;
    private String serviceProvided;
    private String referralStatus;
    private String referralReason;
    private String referralFacilityType;
    private String encounterId;
    private Date nextFollowUpDate;
    private boolean isLatestVisit;
    private List<String> customStatus;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for AssessmentDTO entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class AssessmentDTO {

    private String id;

    private String householdId;

    private String assessmentType;

    private String patientStatus;

    private AssessmentDetailsDTO assessmentDetails;

    private String patientId;

    private String patientReference;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private boolean referred;

    private String referredReasons;

    private Date referredDate;

    private Long visitNumber;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private SummaryDTO summary;

    private String villageId;
}

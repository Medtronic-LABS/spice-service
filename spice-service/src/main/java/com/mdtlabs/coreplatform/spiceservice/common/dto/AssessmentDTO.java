package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;
import java.util.Map;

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

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private SummaryDTO summary;

}
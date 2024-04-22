package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * <p>
 * This is a DTO class for MedicalReviewPregnancySummary Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class MedicalReviewPregnancySummaryDetailsDTO {

    private String id;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private List<String> obstetricExaminations;

    private String obstetricExaminationNotes;

    private String clinicalNotes;

    private Double bmi;

    private Double fundalHeight;

    private Double fetalHeartRate;
}



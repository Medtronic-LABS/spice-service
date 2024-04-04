package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for PregnancyDetails Entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Apr 01, 2024.
 */
@Data
public class PregnancyDetailsDTO {

    private boolean isPregnant;

    private Date lastMenstrualPeriod;

    private int ancVisitAssessment;

    private int pncVisitAssessment;

    private int childHoodVisitAssessment;

    private int ancVisitMedicalReview;

    private int pncVisitMedicalReview;

    private int childHoodVisitMedicalReview;

    private String patientStatus;

}

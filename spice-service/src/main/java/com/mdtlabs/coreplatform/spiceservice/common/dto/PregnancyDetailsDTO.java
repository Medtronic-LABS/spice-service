package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Pregnancy Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class PregnancyDetailsDTO {

    private boolean isPregnant;

    private Date lastMenstrualPeriod;

    private Long ancVisitAssessment;

    private Long pncVisitAssessment;

    private Long childHoodVisitAssessment;

    private Integer ancVisitMedicalReview;

    private Integer pncVisitMedicalReview;

    private Integer childHoodVisitMedicalReview;

    private String patientStatus;

    private Double height;

    private Double pulse;

    private Date estimatedDeliveryDate;

    private String gestationalAge;

    private String noOfFetus;

    private String gravida;

    private String parity;

    private String patientBloodGroup;

    private Double bmi;

    private String smartAncContactDetails;

    private Date dateOfDelivery;

    private Integer noOfNeonates;

    private String neonatePatientId;

}

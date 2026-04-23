package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for pregnancy information.
 * </p>
 *
 * @author Maria Antony Created on May 07, 2024.
 */
@Data
public class PregnancyInfo {

    private String householdMemberId;

    /** Pregnancy episode ID; groups vitals for the same pregnancy. */
    private String pregnancyEpisodeId;

    /** Date of first encounter for this pregnancy episode. */
    private Date startAt;

    /** Date of last encounter for this pregnancy episode. */
    private Date endAt;

    private Integer ancVisitNo;

    /** Latest weight for the episode (from last WEIGHT observation for this episode). */
    private Double ancWeight;

    /** Date of last ANC visit (effective date of last ANC_VISIT_NUMBER observation). */
    private Date ancVisitDate;

    private Date lastMenstrualPeriod;

    private Date estimatedDeliveryDate;

    private Integer pncVisitNo;

    private Date pncCreatedDate;

    private Date dateOfDelivery;

    private Boolean isDeliveryAtHome;

    private Integer noOfNeonates;

    private String neonatePatientId;

    private Integer childVisitNo;

    private Integer ancMedicalReviewVisitNo;

    private Integer pncMotherMedicalReviewVisitNo;

    private Integer pncChildMedicalReviewVisitNo;

    private String neonateOutcome;

    private Boolean isNeonateDeathRecordedByPHU;

    private Integer gravida;

    private Integer parity;

    private Integer numberOfLivingChildren;

    private Date ageOfLastChild;

    // ANC pregnancy details (JSON strings for mobile)
    private String previousPregnancyComplications;
    private String pregnantWomanExistingIllness;
    private String pregnantWomanOnTreatment;
    private String highRiskPregnantWoman;
    private String gapsInAnc;

    // Pregnancy Outcome details (from PREGNANCYOUTCOME assessment)
    private String complicationsDuringDelivery;
    private String typeOfAbortion;
    private Long neonateHouseholdMemberLocalId;

    // PNC mother details (same JSON shape as request)
    private String pncIllness;
    private String highRiskMother;
    private String gapsInPnc;

}
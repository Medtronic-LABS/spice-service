package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for follow up criteria.
 * </p>
 *
 * @author Maria Antony Created on May 16, 2024.
 */
@Data
public class FollowUpCriteria {

    private int malaria;

    private int pneumonia;

    private int diarrhea;

    private int muac;

    private int escalation;

    private int referral;

    private int ancVisit;

    private int pncVisit;

    private int childVisit;

    private int successfulAttempts;

    private int unsuccessfulAttempts;

    private int informedCallAttempts;

    private int notInformedCallAttempts;

    private int followupAttempts;

    private int screeningFollowupRemainingDays;

    private int assessmentFollowupRemainingDays;

    private int medicalReviewFollowupRemainingDays;

    private int lostToFollowupRemainingDays;

    private int screeningRetryAttempts;

    private int missedVisitRetryAttempts;

    private int overdueRetryAttempts;

    private int lostToRetryAttempts;

    private int redRiskRetryAttempts;

    private int immunisation;
}

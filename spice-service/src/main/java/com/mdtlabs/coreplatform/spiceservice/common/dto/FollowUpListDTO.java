package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * Follow-up list item for mobile, enriched from RelatedPerson, Patient, and ServiceRequest.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FollowUpListDTO {

    private Long id;
    private String firstName;
    private String lastName;
    private String gender;
    private Integer age;
    private Boolean referAssessment;
    private Date screeningDateTime;
    private Boolean callCompleted;
    private Boolean callInitiated;
    private Long screeningLogId;
    private List<String> referredReasons;
    private String referredSite;
    private String referredDateSince;
    private Date createdAt;
    private String phoneNumber;
    private Integer retryAttempts;
    private Date assessmentDate;
    private Date nextMedicalReviewDate;
    private Date nextBpAssessmentDate;
    private Date nextBgAssessmentDate;
    private String nationalId;
    private String identityType;
    private String identityValue;
    private String address;
    private List<String> comorbidities;
    private List<String> otherComorbidities;
    private String cvdRiskLevel;
    private String cvdRiskScore;
    private String riskStatus;
    /** Normalized controlled / uncontrolled from latest ncdmedicalreview Encounter. */
    private String patientType;
    /** Latest ncdmedicalreview {@code hasSymptoms} extension (true/false). */
    private Boolean hasSymptoms;
    /**
     * True when last encounter reading meets Red Risk crisis thresholds
     * (SBP ≥ 160 OR DBP ≥ 110 OR RBS/FBS ≥ 15).
     */
    private Boolean crisisLastReading;
    /** Count of {@code ncdmedicalreview} Encounters for this member. */
    private Integer ncdMedicalReviewCount;
    /** Earliest {@code ncdmedicalreview} period.start (tenure / “in the system”). */
    private Date firstMedicalReviewDate;
    /**
     * FHIR Patient resource id (Condition.subject), resolved during patient enrichment.
     * Distinct from {@link #patientId} which is the business patient-id identifier.
     */
    private String patientReference;
    /** Active confirm-diagnosis Diabetes Condition (patient-diagnosis-status). */
    private Boolean hasDiabetes;
    /** Active confirm-diagnosis Hypertension Condition (patient-diagnosis-status). */
    private Boolean hasHypertension;
    private Date enrollmentAt;
    private Date lastCallDate;
    private Date lastReviewDate;
    private Boolean isWillingToVisitUHC;
    private String callStatus;
    private Long villageId;
    private Long unionId;
    private Long callRegisterId;
    private String visitRejectReason;
    private String otherVisitRejectReason;
    private String unSuccessfulCallReason;
    private String memberId;
    private String patientId;
    private String serviceRequestId;
    private String encounterId;

    /**
     * Upazila this row was listed under (the single {@code patientFilter.upazilaIds} entry of the
     * request). The client sends it back as {@code upazilaId} on {@code /tele-support/patient-record}, so
     * that record is read from the same district FHIR partition the list came from. Null when the list
     * was not scoped to exactly one Upazila.
     */
    private Long upazilaId;
}

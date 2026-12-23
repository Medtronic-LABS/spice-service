package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

import lombok.Data;

import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;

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

    private String assessmentType;

    /**
     * UHIS-3826/UHIS-3836: the version of the form ({@link #assessmentType}) this record was captured on, as the phone
     * got it with the form. Resolved into {@code encounter.formVersions} before the record goes to fhir-mapper.
     */
    private Long version;

    private String patientStatus;

    private AssessmentDetailsDTO assessmentDetails;

    private String referredReasons;

    private Date referredDate;

    private Long followUpId;

    private FollowUpDTO followUp;

    private String referralTicketType;

    private SummaryDTO summary;

    private EncounterDetailsDTO encounter;

    private String villageId;

    private String shasthyaShebikaId;

    private BpLogDTO bpLog;

    private GlucoseLogDTO glucoseLog;

    private String patientId;

    private String assessmentOrganizationId;

    private BioDataDTO bioData;

    private BioMetricsDTO bioMetrics;

    private Date assessmentTakenOn;

    private Map<String, String> suicideScreener;

    private Map<String, String> substanceAbuse;

    private MentalHealthDTO phq4;

    private Boolean isReferAssessment;

    private Date dateOfBirth;

    private String memberReference;

    private PatientDTO patient;

    private List<Symptom> symptoms;

    private String riskLevel;

    private String riskMessage;

    private PregnancyDetailsDTO pregnancyAnc;

    private List<SymptomDTO> ncdSymptoms;

    private List<ComplianceDTO> compliance;

    private Map<String, String> assessmentLocation;

    private double cageAid;

    private String cvdRiskLevel;

    private String cvdRiskScoreDisplay;

    private Double cvdRiskScore;

    private Double temperature;
    
    private MentalHealthDTO phq9;

    private MentalHealthDTO gad7;

    private Long siteId;

    private Long userId;

    private String patientReference;

    private List<Map<String, Object>> customizedWorkflows;

    private String riskColorCode;

    private AssessmentTreatmentPlanDTO treatmentPlanResponse;

    private List<String> provisionalDiagnosis;

    private boolean isOldRecord;

    private Date nextBpAssessmentDate;

    private Date nextBgAssessmentDate;

    private Date nextMedicalReviewDate;

    private String type;

    private long updatedAt;

    private Long peerSupervisorId;
}

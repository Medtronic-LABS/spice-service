package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.mdtlabs.coreplatform.spiceservice.common.dto.pregnancy.PregnancyAncDTO;

import lombok.Data;
import java.util.Date;

@Data
public class PatientDetailsResponseDTO {
    private Long id;

    private Long patientId;

    private String gender;

    private Date dateOfBirth;

    private int age;

    private Double height;

    private Double weight;

    private Double bmi;

    private String bmiCategory;

    private Double avgSystolic;

    private Double avgDiastolic;

    private Boolean isRegularSmoker = false;

    private Boolean isPregnant = false;

    private String identityType;

    private String identityValue;

    private String firstName;

    private String middleName;

    private String lastName;

    private String name;

    private String phoneNumber;

    private String phoneNumberCategory;

    private BpLogDTO bpLogDetails;

    private GlucoseLogDTO glucoseLogDetails;

    private PregnancyAncDTO pregnancyAncDetails;

    private String enrollmentAt;

    private String patientStatus;

    private String cvdRiskLevel;

    private String cvdRiskScoreDisplay;

    private String cvdRiskScore;

    private String phq4RiskLevel;

    private String phq4score;
    private String suicidalIdeation;
    private Boolean initialMedicalReview = false;
    private Boolean isConfirmDiagnosis = false;
    private Boolean isHtnDiagnosis = false;

    private Boolean isDiabetesDiagnosis = false;

    private Boolean isGestationalDiabetes = false;

    private String lastMenstrualPeriodDate;

    private String cageAid;

    private String nextBpAssessmentDate;

    private String nextBgAssessmentDate;

    private String nextMedicalReviewDate;

    private String updatedAt;

    private Long updatedBy;
}
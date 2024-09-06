package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;
import java.util.Date;
import java.util.List;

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

    private Double avgPulse;

    private Boolean isRegularSmoker;

    private Boolean isPregnant;

    private String identityType;

    private String identityValue;

    private String name;

    private String firstName;

    private String middleName;

    private String lastName;

    private String phoneNumber;

    private String phoneNumberCategory;

    private String landmark;

    private String enrollmentAt;

    private String patientStatus;

    private String createdAt;

    private String updatedAt;

    private Long programId;

    private String createdBy;

    private String updatedBy;

    private String cageAid;

    private String cvdRiskLevel;

    private String cvdRiskScoreDisplay;

    private String cvdRiskScore;

    private String phq4RiskLevel;

    private String phq4score;

    private String gad7Score;

    private String gad7RiskLevel;

    private String phq9Score;

    private String phq9RiskLevel;

    private String suicidalIdeation;

    private String glucoseUnit;

    private Double glucoseValue;

    private String glucoseType;

    private Date glucoseDateTime;

    private List<DiabetesDTO> diabetes;

    private String diabetesOtherSymptoms;

    private Date lastMealTime;

    private Double hba1c;

    private String hba1cUnit;

    private Date hba1cDateTime;

    private List<BpLogDetailsDTO> bpLogDetails;

    private Boolean isPhq9;

    private Boolean redRiskPatient;

    private Boolean initialMedicalReview;

    private Boolean isConfirmDiagnosis;

    private Boolean isHtnDiagnosis;

    private Boolean isDiabetesDiagnosis;

    private Boolean isGestationalDiabetes;

    private String lastMenstrualPeriodDate;

    private String estimatedDeliveryDate;

    private String nextBpAssessmentDate;

    private String nextBgAssessmentDate;

    private String nextMedicalReviewDate;
}
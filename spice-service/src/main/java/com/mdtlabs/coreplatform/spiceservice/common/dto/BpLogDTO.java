package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.mdtlabs.coreplatform.spiceservice.common.YesNoBooleanDeserializer;
import com.mdtlabs.coreplatform.spiceservice.common.YesNoBooleanSerializer;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * This DTO class for BP log.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class BpLogDTO {

    private double avgSystolic;

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean isBeforeHtnDiagnosis;

    private double avgDiastolic;

    private String avgBloodPressure;

    private List<BpLogDetailsDTO> bpLogDetails;

    private Integer avgPulse;

    private Double temperature;

    private String cvdRiskLevel;

    private Double cvdRiskScore;

    private String cvdRiskScoreDisplay;

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean isRegularSmoker;

    private String type;

    private String patientId;

    private String riskLevel;

    private Date bpTakenOn;

    private Date createdAt;

    private String assessmentOrganizationId;

    private String relatedPersonFhirId;

    private String encounterId;

    private List<String> symptoms;

    private ProvenanceDTO provenance;

    private BioDataDTO bioData;

    private BioMetricsDTO bioMetrics;

    private Double weight;

    private Double height;

    private Double bmi;

    private String bmiCategory;

    private String isBeforeDiabetesDiagnosis;

    private String medicationFrequencyBp;

    private String diagnosedBP;

    private String diagnosedBPMedication;

    /**
     * NCD symptoms (with their meta {@code value} code and {@code type}) recorded
     * during a medical review. Forwarded onto the assessment so the symptom
     * observation converter persists them. Null for the standalone bp-log flow.
     */
    private List<SymptomDTO> ncdSymptoms;

}

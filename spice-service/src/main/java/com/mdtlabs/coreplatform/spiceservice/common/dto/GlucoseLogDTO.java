package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.mdtlabs.coreplatform.spiceservice.common.YesNoBooleanDeserializer;
import com.mdtlabs.coreplatform.spiceservice.common.YesNoBooleanSerializer;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * This DTO class for Glucose log details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
@NoArgsConstructor
public class GlucoseLogDTO {

    private String createdBy;

    private String updatedBy;

    private String diabetesOtherSymptoms;

    private String glucoseUnit;

    private Date glucoseDateTime;

    private String glucoseType;

    private List<DiabetesDTO> diabetes;

    private Double glucoseValue;

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean isBeforeDiabetesDiagnosis;

    private Date lastMealTime;

    private Double hba1c;

    private String hba1cUnit;

    private Date hba1cDateTime;

    private String type;

    private Date bgTakenOn;

    private Date createdAt;

    private String patientId;

    private String relatedPersonFhirId;

    private String assessmentOrganizationId;

    private String encounterId;

    private List<String> symptoms;

    private ProvenanceDTO provenance;

    private BioMetricsDTO bioMetrics;

    private BioDataDTO bioData;

    private Double glucose;

    private String medicationFrequencyBg;

    private String diagnosedGlucose;

    private String diagnosedGlucoseMedication;

    public GlucoseLogDTO(GlucoseLogDTO source) {
        this.createdBy = source.createdBy;
        this.updatedBy = source.updatedBy;
        this.diabetesOtherSymptoms = source.diabetesOtherSymptoms;
        this.glucoseUnit = source.glucoseUnit;
        this.glucoseDateTime = source.glucoseDateTime != null ? new Date(source.glucoseDateTime.getTime()) : null;
        this.glucoseType = source.glucoseType;
        this.diabetes = source.diabetes != null ? new ArrayList<>(source.diabetes) : null;
        this.glucoseValue = source.glucoseValue;
        this.isBeforeDiabetesDiagnosis = source.isBeforeDiabetesDiagnosis;
        this.lastMealTime = source.lastMealTime != null ? new Date(source.lastMealTime.getTime()) : null;
        this.hba1c = source.hba1c;
        this.hba1cUnit = source.hba1cUnit;
        this.hba1cDateTime = source.hba1cDateTime != null ? new Date(source.hba1cDateTime.getTime()) : null;
        this.type = source.type;
        this.bgTakenOn = source.bgTakenOn != null ? new Date(source.bgTakenOn.getTime()) : null;
        this.createdAt = source.createdAt != null ? new Date(source.createdAt.getTime()) : null;
        this.patientId = source.patientId;
        this.relatedPersonFhirId = source.relatedPersonFhirId;
        this.assessmentOrganizationId = source.assessmentOrganizationId;
        this.encounterId = source.encounterId;
        this.symptoms = source.symptoms != null ? new ArrayList<>(source.symptoms) : null;
        this.provenance = source.provenance;
        this.bioMetrics = source.bioMetrics;
        this.bioData = source.bioData;
        this.glucose = source.glucose;
        this.medicationFrequencyBg = source.medicationFrequencyBg;
        this.diagnosedGlucose = source.diagnosedGlucose;
        this.diagnosedGlucoseMedication = source.diagnosedGlucoseMedication;
    }

}

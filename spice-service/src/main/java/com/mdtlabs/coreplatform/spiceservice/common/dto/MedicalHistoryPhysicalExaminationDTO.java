package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for ANC medical history and physical examination section.
 */
@Data
public class MedicalHistoryPhysicalExaminationDTO {

    private String edema;
    private Double weight;
    private Double height;
    private Double bmi;
    private String systolic;
    private Integer diastolic;
    private Integer pulse;
    private Double temperature;
    private Double fundalHeight;
    private String weightUnit;
    private String heightUnit;
    private String systolicUnit;
    private String diastolicUnit;
    private String pulseUnit;
    private String temperatureUnit;
    private String fundalHeightUnit;
    private List<String> pregnantWomanExistingIllness;
    private List<String> pregnantWomanOnTreatment;
    private List<String> previousPregnancyComplications;
    private List<String> highRiskPregnantWoman;
    private List<String> gapsInAnc;
}

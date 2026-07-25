package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.Map;

import lombok.Data;

@Data
public class PatientFilterRequestDTO {

    private boolean isDefaultPcFilter;

    private String patientStatus;

    private Long subVillageId;

    private Long villageId;

    private String healthCondition;

    private Map<String, Date> customRegistrationDate;

    private String registrationDate;

    private String cvdRisk;

    private String diagnosisType;

    private String riskStatus;

    /** Filter by controlled / uncontrolled from latest NCD medical review. */
    private String patientType;
}

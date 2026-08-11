package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

import lombok.Data;

@Data
public class PatientFilterRequestDTO {

    private boolean isDefaultPcFilter;

    private String patientStatus;

    private Long subVillageId;

    private Long villageId;

    /** Upazila (chiefdom) ids used by HE to scope follow-up lists. */
    private List<Long> upazilaIds;

    private String healthCondition;

    private Map<String, Date> customRegistrationDate;

    private String registrationDate;

    private String cvdRisk;

    private String diagnosisType;

    private String riskStatus;

    /** Filter by controlled / uncontrolled from latest NCD medical review. */
    private String patientType;

    /** Filter Tele Support follow-up list by days since last call, e.g. "EQ_10", "GT_10", "LT_10". */
    private String daysSinceLastCall;
}

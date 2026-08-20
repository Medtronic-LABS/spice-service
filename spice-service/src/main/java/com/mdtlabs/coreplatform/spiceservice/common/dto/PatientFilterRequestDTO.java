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

    /**
     * Filter Tele Support follow-up list by complete calendar days since
     * {@code lastCallDate}.
     * <p>
     * Format: {@code OPERATOR_DAYS} where {@code OPERATOR} is one of
     * {@code EQ}, {@code GT}, {@code LT} (case-insensitive) and {@code DAYS} is a
     * non-negative integer. Examples: {@code EQ_10}, {@code GT_10}, {@code LT_10}.
     * Blank/null means no filter. Any other operator, a missing {@code _DAYS}
     * suffix, or a non-integer/{@code DAYS < 0} value is rejected with HTTP 400.
     * </p>
     */
    private String daysSinceLastCall;
}

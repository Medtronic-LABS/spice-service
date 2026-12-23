package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * <p>
 * This is a DTO class to show the patient count details. HE and both TeleCounsellor roles get
 * {@link DashboardKpiDetails} instead, which has only {@code kpis} (UHIS-4064).
 * </p>
 *
 * @author shrikanth Created on September 17, 2024.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@JsonPropertyOrder({"screened", "assessed", "registered", "referred", "dispensed", "investigated",
        "nutritionistLifestyleCount", "psychologicalNotesCount", "medicalReview", "hypertensionOnly", "diabetesOnly",
        "hypertensionAndDiabetes", "kpis"})
public class DashboardDetails extends DashboardKpiDetails {

    private long screened;

    private long assessed;

    private long registered;

    private long referred;

    private long dispensed;

    private long investigated;

    private long nutritionistLifestyleCount;

    private long psychologicalNotesCount;

    private long medicalReview;

    /**
     * Patients registered in the dashboard date range with an active Hypertension and no active
     * Diabetes diagnosis. Filled for the NURSE role; {@code null} when the nurse's patient scope could not be
     * resolved, which is different from a genuine {@code 0}; zero for other roles.
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Long hypertensionOnly = 0L;

    /**
     * Patients registered in the dashboard date range with an active Diabetes and no active
     * Hypertension diagnosis. Filled for the NURSE role; {@code null} when the nurse's patient scope could not be
     * resolved, which is different from a genuine {@code 0}; zero for other roles.
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Long diabetesOnly = 0L;

    /**
     * Patients registered in the dashboard date range with both an active Hypertension and an active
     * Diabetes diagnosis. Filled for the NURSE role; {@code null} when the nurse's patient scope could not be
     * resolved, which is different from a genuine {@code 0}; zero for other roles.
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Long hypertensionAndDiabetes = 0L;
}

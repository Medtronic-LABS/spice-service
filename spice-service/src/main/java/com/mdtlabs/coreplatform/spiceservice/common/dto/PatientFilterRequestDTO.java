package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;

@Data
public class PatientFilterRequestDTO {

    private boolean isDefaultPcFilter;

    private String patientStatus;

    private Long subVillageId;

    private Long villageId;

    /**
     * Upazila (chiefdom) ids. Used by HE to scope follow-up lists, and by the Nurse's My Patient
     * search ({@code /patient/search}) as the selected upazila (first element only).
     */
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

    /**
     * Whether this filter carries no search criteria at all. fhir-mapper's {@code /patient/search}
     * switches from the RelatedPerson (all members) search to the Patient-only search whenever a
     * {@code patientFilter} object is present, so an empty filter must be dropped rather than sent.
     * <p>
     * Keep this in sync with the fields above: a new criteria field that is not checked here would
     * be silently discarded by callers that drop "empty" filters.
     * </p>
     *
     * @return {@code true} when no field holds a criteria value
     */
    public boolean hasNoCriteria() {
        return !isDefaultPcFilter
                && StringUtils.isBlank(patientStatus)
                && Objects.isNull(subVillageId)
                && Objects.isNull(villageId)
                && (Objects.isNull(upazilaIds) || upazilaIds.isEmpty())
                && StringUtils.isBlank(healthCondition)
                && (Objects.isNull(customRegistrationDate) || customRegistrationDate.isEmpty())
                && StringUtils.isBlank(registrationDate)
                && StringUtils.isBlank(cvdRisk)
                && StringUtils.isBlank(diagnosisType)
                && StringUtils.isBlank(riskStatus)
                && StringUtils.isBlank(patientType)
                && StringUtils.isBlank(daysSinceLastCall);
    }
}

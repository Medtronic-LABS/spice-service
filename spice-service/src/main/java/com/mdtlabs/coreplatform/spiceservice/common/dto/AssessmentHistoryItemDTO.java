package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * DTO for a single item in member assessment history list.
 * Flat structure tagged with householdMemberId, consistent with PregnancyInfo pattern.
 */
@Data
public class AssessmentHistoryItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String householdMemberId;
    /** SS (Shasthya Shebika) tagged when this assessment's Encounter was created (UHIS-2556); may be {@code null}. */
    private String shasthyaShebikaId;
    private Map<String, String> observations;
    private String practitionerId;
    private String serviceProvidedByName;
    private String serviceProvidedByRole;
    private String facilityName;
    private Date visitDate;
    private String serviceProvided;
    private String referralStatus;
    private String referralReason;
    private String referralFacilityType;
    private String encounterId;
    private Date nextFollowUpDate;
    private boolean isLatestVisit;
    private List<String> customStatus;
    /**
     * Populated only when serviceProvided = CHILD_IMMUNIZATION: one entry per vaccine dose recorded
     * on this encounter (name, given/missed status, date given, missed reason) — kept separate from
     * the generic {@link #observations} map.
     */
    private List<ChildVaccinationDTO> immunization;
}

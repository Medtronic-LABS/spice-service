package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * This DTO class for PNC child observation.
 * Shape aligned to assessment create API JSON (assessmentDetails.pncChild).
 *
 * @author Karthick M created on Mar 11, 2024
 */
@Data
public class PncChildDTO {

    private Integer visitNo;

    private Boolean congenitalDefect;

    private Integer weight;

    private String childReferral;

    private String childReferralFacilityType;

    private List<String> childFeedLast24Hrs;

    private String otherChildFeed;

    private Integer hrsBreastFed;

    private String anyIllness;

    private List<String> childIllnessType;

    private Integer monthAdditionalFeedGiven;

    private Boolean childBreastFeeding;

    private Boolean additionalFood24Hrs;

    private Boolean receivedVaccine;

    private Boolean dewormingMedicine;

}

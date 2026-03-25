package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.mdtlabs.coreplatform.spiceservice.common.YesNoBooleanDeserializer;
import com.mdtlabs.coreplatform.spiceservice.common.YesNoBooleanSerializer;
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

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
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

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean childBreastFeeding;

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean additionalFood24Hrs;

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean receivedVaccine;

    @JsonDeserialize(using = YesNoBooleanDeserializer.class)
    @JsonSerialize(using = YesNoBooleanSerializer.class)
    private Boolean dewormingMedicine;

}

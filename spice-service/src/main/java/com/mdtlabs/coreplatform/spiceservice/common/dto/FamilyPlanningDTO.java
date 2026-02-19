package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

@Data
public class FamilyPlanningDTO {

    private String referral;

    private List<String> familyPlanningMethods;

    private String ageOfLastChild;

    private String numberOfLivingChildren;

    private String desireForChildrenInFuture;
}

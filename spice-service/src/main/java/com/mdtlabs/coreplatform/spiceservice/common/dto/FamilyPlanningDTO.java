package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

@Data
public class FamilyPlanningDTO {

    private Boolean isUsingFamilyPlanningMethod;

    private List<String> familyPlanningMethods;

    private String otherFamilyPlanningMethod;

    private Boolean hasSideEffects;

    private String sideEffectsDescription;

    private Boolean needsOtherFamilyPlanningMethod;

    private String condomsStatus;

    private String contraceptiveStatus;
}

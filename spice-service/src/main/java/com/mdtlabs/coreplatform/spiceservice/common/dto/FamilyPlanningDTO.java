package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class FamilyPlanningDTO {

    private Boolean isUsingFamilyPlanningMethod;

    private String familyPlanningMethod;

    private Boolean hasSideEffects;

    private String sideEffectsDescription;

    private Boolean needsOtherFamilyPlanningMethod;

    private String condomsStatus;

    private String contraceptiveStatus;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * DTO for Eye Care assessment details.
 */
@Data
public class EyeCareDTO {

    private List<String> eyeTestOutcomes;

    private String typeOfFrame;

    private String haveTheGlassesBeenSold;

    private String firstTimeUser;
    
    private String glassPower;
    
    private String typeOfGlass;

    private String referPlace;
}


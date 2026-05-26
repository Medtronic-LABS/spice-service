package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * DTO for Eye Care assessment details.
 * <p>
 * {@code eyeTestOutcomes} binds JSON arrays, e.g. {@code "eyeTestOutcomes": ["presbyopia"]}.
 * </p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EyeCareDTO {

    private List<String> eyeTestOutcomes;

    private String typeOfFrame;

    private String haveTheGlassesBeenSold;

    private String firstTimeUser;

    private String glassPower;

    private String typeOfGlass;

    private String referPlace;
}

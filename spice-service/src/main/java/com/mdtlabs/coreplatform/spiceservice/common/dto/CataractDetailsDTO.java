package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * DTO for Cataract clinical section.
 */
@Data
public class CataractDetailsDTO {

    private List<String> reason;

    private String pseudophakiaPostCataractSurgery;

    private String ncdServiceProvided;

    private List<String> eyeTestOutcomes;

    private String typeOfFrame;

    private String haveTheGlassesBeenSold;

    private String firstTimeUser;

    private String glassPower;

    private String typeOfGlass;

    private String referPlace;

    private List<String> historyOfOtherDiseases;

    private List<String> operationName;

    private String patientReferredForOperation;
}


package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * DTO for ANC point of care investigations section.
 */
@Data
public class PointOfCareInvestigationsDTO {

    private String urinaryAlbumin;
    private String urinaryBilirubin;
    private String urinarySugar;
    private String bloodSugar;
    private Double bloodSugarFasting;
    private Double bloodSugarRandom;
    private Double hemoglobin;
    private String bloodSugarFastingUnit;
    private String bloodSugarRandomUnit;
    private String hemoglobinUnit;
}

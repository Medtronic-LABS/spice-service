package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;


@Data
public class LabTestDTO {

    private Long id;

    private String name;

    private String unit;

    private String genderValue;

    private Integer minValue;

    private Integer maxValue;

    private Long tenantId;

    private Long countryId;
}

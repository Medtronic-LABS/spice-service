package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

@Data
public class MedicationDTO {

	private Long id;
    
    private String name;

	private Long classificationId;

	private Long dosageFormId;

	private Long brandId;

    private String classificationName;

	private String brandName;

	private String dosageFormName;

    private Long countryId;

    private Long tenantId;

}

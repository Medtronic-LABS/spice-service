package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * This is a DTO class for village entity.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class VillageDTO {

    private Long id;

    private String name;

    private String code;

    private HealthFacilityDTO healthFacility;
    
}

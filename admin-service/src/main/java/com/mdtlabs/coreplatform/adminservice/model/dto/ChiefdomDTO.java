package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * This is a DTO class for Chiefdom entity.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class ChiefdomDTO {

    private Long id;
    
    private String name;

    private String code;

    private Long tenantId;

    private DistrictDTO district;
}

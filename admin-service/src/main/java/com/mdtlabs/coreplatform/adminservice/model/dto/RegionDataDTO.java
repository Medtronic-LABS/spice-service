package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * This is a DTO class for Response handling.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class RegionDataDTO {
    
    private Long id;

    private String name;

    private String type;

    private Long countryId;
    private String countryName;

    private String districtName;
    private Long districtId;


    private String chiefdomName;
    private Long chiefdomId;

}

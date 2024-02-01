package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

import lombok.Data;

/**
 * This is a DTO class for request handling.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class HealthFacilityDTO {

    private Long id;
    
    private String name;

    private String type;

    private String phuFocalPersonName;

    private String phuFocalPersonNumber;

    private String address;

    private DistrictDTO district;

    private ChiefdomDTO chiefdom;

    private Long cityId;

    private String latitude;

    private String longitide;

    private String postalCode;

    private String language;

    private List<Village> linkedVillages;

    private Long tenantId;

    // private List<UserResponseDTO> users;

}

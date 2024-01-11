package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

import lombok.Data;

@Data
public class HealthFaclilityDTO {

    private Long id;
    
    private String name;

    private String type;

    private String phuFocalPersonName;

    private String phuFocalPersonNumber;

    private String address;

    private Long districtId;

    private Long chiefdomId;

    private Long cityId;

    private String latitude;

    private String longitide;

    private String postalCode;

    private String language;

    private List<Village> linkedVillages;

    private Long tenantId;

    // private List<UserResponseDTO> users;

}

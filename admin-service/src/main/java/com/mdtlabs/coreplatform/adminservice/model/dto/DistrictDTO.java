package com.mdtlabs.coreplatform.adminservice.model.dto;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;

import lombok.Data;

/**
 * This is a DTO class for District entity.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class DistrictDTO {

    private Long id;
    
    private String name;

    private String code;

    private Long tenantId;

    private CountryDTO country;
}

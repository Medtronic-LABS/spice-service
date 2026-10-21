package com.mdtlabs.coreplatform.adminservice.model.dto;


import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;

import java.util.Set;

/**
 * This is a DTO class for program entity. It carries only DTOs, built while the persistence
 * context is open, so it can be serialized after the transaction has ended.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class ProgramDetailsDTO {

    private Long id;
    
    private boolean isDeleted;

    private boolean isActive;

    private String name;

    private CountryDTO country;

    private Long tenantId;

    private Set<HealthFacilityDTO> healthFacilities;

    private Set<Long> deletedHealthFacilities;

}

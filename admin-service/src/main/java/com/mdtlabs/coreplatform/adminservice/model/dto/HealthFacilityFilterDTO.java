package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;

/**
 * This is a DTO class for request handling.
 * 
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class HealthFacilityFilterDTO {

    private Long id;
    
    private String name;

    private Long tenantId;

}

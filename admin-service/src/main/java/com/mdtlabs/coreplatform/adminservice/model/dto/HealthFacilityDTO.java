package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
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

    private Long districtId;

    private Long chiefdomId;

    private String chiefdomName;

    private String districtName;

    private String cityName;

    private String latitude;

    private String longitude;

    private String postalCode;

    private String language;

    private List<VillageDTO> linkedVillages;

    private Long tenantId;

    private String fhirId;

    private List<ClinicalWorkflow> clinicalWorkflows;

    private List<UserResponseDTO> peerSupervisors;

}

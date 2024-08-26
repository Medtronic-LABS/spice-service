package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;

/**
 * This a DTO class for user static data.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StaticUserDataResponseDTO {

    private List<HealthFacilityDTO> nearestHealthFacilities;

    private List<VillageDTO> villages;

    private HealthFacilityDTO defaultHealthFacility;

    private Menu menu;

    private UserResponseDTO userProfile;

    private Set<ClinicalWorkflow> clinicalWorkflows;

    private Set<Long> clinicalIds;

    private Map<String, String> consentForm;

    private List<HealthFacilityDTO> userHealthFacilities;

    private List<UserResponseDTO> mobileUsers;

    private List<HealthFacilityDTO> healthFacilities;

    private Boolean smartAncEnabled;

    private List<FrequencyDTO> frequency;
}

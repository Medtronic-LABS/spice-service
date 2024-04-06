package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;

import lombok.Data;

/**
 * This a DTO class for user static data.
 */
@Data
public class StaticUserDataResponseDTO {
    
    private List<HealthFacilityDTO> nearestHealthFacilities;

    private List<VillageDTO> villages;

    private HealthFacilityDTO defaultHealthFacility;

    private Menu menu;

    private UserResponseDTO userProfile;

    private Set<ClinicalWorkflow> clinicalWorkflows;

    private Set<String> clinicalNames;

    public List<VillageDTO> getVillages() {
        if (Objects.isNull(this.villages) || this.villages.isEmpty()) {
            return this.defaultHealthFacility.getLinkedVillages();
        }
        return this.villages;
    }

}

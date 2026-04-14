package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BranchByRegionRequest {

    /**
     * List of union (village) IDs to resolve branches for.
     */
    @Size(max = 500, message = "unionIds size must not exceed 500")
    private List<Long> unionIds;

    /**
     * List of district IDs to fetch branches for.
     */
    @Size(max = 500, message = "districtIds size must not exceed 500")
    private List<Long> districtIds;

    /**
     * List of chiefdom IDs to fetch branches for.
     */
    @Size(max = 500, message = "chiefdomIds size must not exceed 500")
    private List<Long> chiefdomIds;

    @AssertTrue(message = "At least one of unionIds, districtIds, or chiefdomIds must be provided")
    public boolean hasAtLeastOneFilter() {
        return (unionIds != null && !unionIds.isEmpty())
                || (districtIds != null && !districtIds.isEmpty())
                || (chiefdomIds != null && !chiefdomIds.isEmpty());
    }

}

package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BranchByUnionRequest {

    /**
     * List of union (village) IDs to resolve branches for.
     * Must not be null; an empty list is treated as "no unions selected" and returns an empty branch list.
     */
    @NotNull(message = "unionIds must not be null")
    @Size(max = 500, message = "unionIds size must not exceed 500")
    private List<Long> unionIds;

}

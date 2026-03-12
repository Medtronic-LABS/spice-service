package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DTO for a single Shasthya Shebika item in the combined Kormi-with-Shebikas request.
 * When {@code id} is null, the item is created; when present, the existing SS is updated.
 *
 * @author UHIS Team
 * @since Mar 2, 2026
 */
@Data
public class ShasthyaShebikaItemDTO {

    /**
     * Shasthya Shebika entity ID. If present, update existing; if null, create new.
     */
    private Long id;

    @NotBlank(message = "SS name is required")
    private String name;

    @NotBlank(message = "SS ID is required")
    private String ssId;

    private String phoneNumber;

    private List<Long> subVillageIds;
}

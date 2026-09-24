package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DTO for a single Shasthya Shebika item in the combined Kormi-with-Shebikas request.
 * When {@code id} is null, the item is created; when present, the existing SS is updated.
 * Optional {@code active}: when {@code true} or {@code false}, sets activation; when omitted (null), leaves unchanged on update and defaults to active on create.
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

    /**
     * When non-null, activate or deactivate this SS. Null on update means no change; on create, treated as active.
     */
    @JsonProperty("isActive")
    @JsonAlias({ "active", "is_active", "isActive" })
    private Boolean isActive;

    @JsonAlias("effective_from")
    private Date effectiveFrom;

    @JsonAlias("effective_to")
    private Date effectiveTo;
}

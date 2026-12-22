package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * UHIS-3210: request to upsert the menu of a role for a country (null = all countries) and app type.
 * Items not listed are off.
 */
@Data
public class MenuUpdateDTO {

    @NotBlank
    private String roleName;

    private Long countryId;

    @NotBlank
    private String appType;

    @NotNull
    @Valid
    private List<MenuItemUpdateDTO> items;
}

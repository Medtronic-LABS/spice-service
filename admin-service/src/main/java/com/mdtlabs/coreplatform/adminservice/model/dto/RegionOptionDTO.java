package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Lightweight id/name option for the country-wide region dropdowns.
 * {@code parentId} is null for divisions.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegionOptionDTO {

    private Long id;

    private String name;

    private Long parentId;

    public RegionOptionDTO(Long id, String name) {
        this.id = id;
        this.name = name;
    }
}

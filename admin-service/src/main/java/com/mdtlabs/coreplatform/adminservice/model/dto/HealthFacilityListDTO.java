package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * Slim projection of a health facility used by the health facility grid,
 * populated directly via a JPQL constructor expression so no entity hydration
 * or DTO mapping of villages/workflows/culture happens for rows the grid never displays.
 * <p>
 * For the full facility record (including {@code fhirId} and {@code linkedVillages}), use
 * {@code POST /healthfacility/list-full}.
 * </p>
 *
 * @author Karthick M Created on 30 Jun 2024
 */
@Data
public class HealthFacilityListDTO {

    private Long id;

    private String name;

    private String type;

    private DistrictDTO district;

    private ChiefdomDTO chiefdom;

    private Long tenantId;

    private boolean isActive;

    public HealthFacilityListDTO() {
    }

    public HealthFacilityListDTO(Long id, String name, String type, DistrictDTO district, ChiefdomDTO chiefdom,
                                  Long tenantId, boolean isActive) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.district = district;
        this.chiefdom = chiefdom;
        this.tenantId = tenantId;
        this.isActive = isActive;
    }
}

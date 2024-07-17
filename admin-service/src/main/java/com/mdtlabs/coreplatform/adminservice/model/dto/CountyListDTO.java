package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

@Data
public class CountyListDTO {
    public CountyListDTO(long id, String name, Long tenantId) {
        super();
        this.id = id;
        this.name = name;
        this.tenantId = tenantId;
    }

    public CountyListDTO() {
        super();
    }

    private long id;
    private String name;
    private int subCountyCount;
    private int healthFacilityCount;
    private Long tenantId;
}

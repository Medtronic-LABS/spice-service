package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Branch response DTO with nested district and chiefdom objects (for list, getById, listByUser).
 * Matches the shape expected by clients: id, position counts, name, code, currentAccountCode,
 * district { id, name, code, tenantId, ... }, chiefdom { id, name, code, tenantId, districtName, ... }.
 */
@Data
@NoArgsConstructor
public class BranchResponseDTO {

    private Long id;
    private String name;
    private String code;
    private String currentAccountCode;
    private Integer skPositionCount;
    private Integer ssPositionCount;
    private Integer poPositionCount;
    private Integer foPositionCount;
    private DistrictDTO district;
    private ChiefdomDTO chiefdom;
    private Boolean isActive;
}

package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * DTO for division list/details responses.
 */
@Data
public class DivisionDTO {

    private Long id;

    private String name;

    private String code;

    private Long tenantId;

    private Long countryId;
}

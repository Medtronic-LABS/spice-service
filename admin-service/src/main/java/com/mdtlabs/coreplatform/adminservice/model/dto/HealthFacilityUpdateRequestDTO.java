package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * The facility update, and the check before a facility is created (UHIS-4058), with what only admin-service needs; the
 * extra field is not passed on to other services.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class HealthFacilityUpdateRequestDTO extends HealthFacilityRequestDTO {

    /** Keys of the KPIs and service recipients unchecked at the facility. Null (an older page) leaves them alone. */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<String> unselectedItems;
}

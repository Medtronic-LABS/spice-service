package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.validation.Valid;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;

/**
 * Request DTO for POST /healthfacility/create when also adding users (e.g. organization/create-healthfacility flow).
 * <ul>
 *   <li>Facility fields are at root level (same as {@link HealthFacilityRequestDTO}) for backward compatibility.</li>
 *   <li>When {@code userAddRequests} is present, after creating the facility each user is added; for any user with
 *       {@code shasthyaShebikas} the same flow as POST /shasthya-shebika/kormi-with-shebikas is used (create SK + SS).</li>
 * </ul>
 *
 * @author UHIS Team
 * @since Mar 6, 2026
 */
@Data
public class CreateHealthFacilityRequestDTO {

    @Valid
    @JsonUnwrapped
    private HealthFacilityRequestDTO facility;

    /**
     * Optional list of users to add after creating the facility. Each item can include optional
     * {@code shasthyaShebikas}; when present, the Kormi-with-Shebikas flow is used for that user.
     */
    private List<@Valid HealthFacilityUserAddRequestDTO> userAddRequests;

    /**
     * Keys of the dashboard KPIs, service recipients and tele support items unchecked at the new facility (UHIS-4058).
     * Null (an older page) keeps every item on.
     */
    private List<String> unselectedItems;
}

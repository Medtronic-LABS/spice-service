package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.validation.Valid;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;

/**
 * Request DTO for POST /healthfacility/user-add and PUT /healthfacility/user-update.
 * Supports two flows:
 * <ul>
 *   <li>Plain user add/update: send only user fields (same as {@link UserRequestDTO} at root).
 *       No {@code shasthyaShebikas} field.</li>
 *   <li>Shasthya Kormi (SK) with Shebikas: send user fields plus {@code shasthyaShebikas}.
 *       When present, the flow is routed to the same logic as POST/PUT /shasthya-shebika/kormi-with-shebikas
 *       (create/update SK user and sync SS list).</li>
 * </ul>
 * Backward compatible: existing clients sending only user fields behave as before.
 *
 * @author UHIS Team
 * @since Mar 6, 2026
 */
@Data
public class HealthFacilityUserAddRequestDTO {

    /**
     * User details. With {@code @JsonUnwrapped}, user fields can be sent at root level
     * so the request body remains backward compatible with the previous {@link UserRequestDTO}-only contract.
     */
    @Valid
    @JsonUnwrapped
    private UserRequestDTO user;

    /**
     * When non-null, the request is treated as Shasthya Kormi (SK) with Shebikas:
     * the same flow as POST /shasthya-shebika/kormi-with-shebikas is used.
     * Can be an empty list (SK with no shebikas).
     */
    private List<@Valid ShasthyaShebikaItemDTO> shasthyaShebikas;

    /**
     * Branch IDs to assign to the user (user_branch table). When sent at request root,
     * the controller merges this into the user before calling the user service.
     * <p>
     * Semantics for update flows:
     * <ul>
     *     <li>{@code null} &rarr; do not change existing branch assignment</li>
     *     <li>empty list ({@code []}) &rarr; assign no branches / clear existing branch assignment</li>
     * </ul>
     * Validation of branch IDs (existence and tenant ownership) is handled by downstream
     * user/branch services.
     */
    @JsonAlias({"branch_ids", "branches"})
    private List<Long> branchIds;
}

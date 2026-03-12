package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;

/**
 * Combined request DTO to create or update a Shasthya Kormi user and their assigned Shasthya Shebikas.
 * <ul>
 *   <li>If {@code shasthyaKormi.id} is null: create new user with role ShasthyaKormi, then create all shebikas.</li>
 *   <li>If {@code shasthyaKormi.id} is present: update that user, then add/update/remove shebikas as per list.</li>
 * </ul>
 * Shebika list semantics: items with {@code id} null are created; items with {@code id} set are updated;
 * any existing shebika for this Kormi not in the list are soft-deleted.
 *
 * @author UHIS Team
 * @since Mar 2, 2026
 */
@Data
public class ShasthyaKormiWithShebikasRequestDTO {

    @NotNull(message = "Shasthya Kormi user details are required")
    @Valid
    private UserRequestDTO shasthyaKormi;

    /**
     * List of Shasthya Shebikas to assign to this Kormi. Can be empty.
     * Each item with id=null is created; each with id set is updated.
     * Existing shebikas for this Kormi not in the list are removed (soft delete).
     */
    private List<@Valid ShasthyaShebikaItemDTO> shasthyaShebikas;
}

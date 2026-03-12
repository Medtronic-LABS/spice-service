package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;

/**
 * Response DTO for the combined Kormi-with-Shebikas API, returning the saved
 * Shasthya Kormi user and their list of Shasthya Shebikas.
 *
 * @author UHIS Team
 * @since Mar 2, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShasthyaKormiWithShebikasResponseDTO {

    private UserResponseDTO shasthyaKormi;
    private List<ShasthyaShebikaDTO> shasthyaShebikas;
}

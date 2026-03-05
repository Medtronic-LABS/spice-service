package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for ANC danger signs and risk identification section.
 */
@Data
public class DangerSignsRiskIdentificationDTO {

    private List<String> dangerSignsExperienced13_27;
    private List<String> dangerSignsExperienced12;
    private List<String> dangerSignsExperienced28_40;
}

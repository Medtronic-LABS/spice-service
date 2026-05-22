package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * This class contains fields needed for patient history.
 *
 * @author Vishwaeaswaran M created on Apr 27, 2026
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PatientHealthHistoryDTO {

    private String heartAttack;

    private String stroke;

    private String kidneyDisease;

    private String copd;
}

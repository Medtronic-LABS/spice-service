package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * This DTO class for BP log.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class BpLogDTO {
    private double avgSystolic;
    private Boolean isBeforeHtnDiagnosis;
    private double avgDiastolic;
    private String avgBloodPressure;
    private List<BpLogDetailsDTO> bpLogDetails;
}

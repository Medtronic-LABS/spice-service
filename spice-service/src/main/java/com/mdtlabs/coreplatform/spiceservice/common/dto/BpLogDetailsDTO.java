package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * This DTO class for Bp log details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class BpLogDetailsDTO {
    private Integer systolic;
    private Integer diastolic;
    private Integer pulse;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * This DTO class for Bio metrics details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class BioMetricsDTO {
    private String gender;
    private Boolean isRegularSmoker;
    private Double weight;
    private String bmiCategory;
    private Double age;
    private Double height;
    private Double bmi;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for NCD Details.
 * </p>
 *
 * @Author Arathi Prabakaran Created on March 11, 2025.
 */
@Data
public class NCDDetails {
    private Long id;
    private Double height;
    private Double weight;
    private Double waistCircumference;
    private Double bmi;
    private Boolean isFamilyDHDiagnosed;
    private Boolean isSmoker;
    private Boolean isAlcoholic;
}

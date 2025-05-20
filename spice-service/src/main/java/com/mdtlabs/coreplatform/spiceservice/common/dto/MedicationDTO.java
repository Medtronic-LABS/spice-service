package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * This is a DTO class for Medication entity.
 *
 * @author Divya S Created on 19 Jun 2025
 */
@Data
public class MedicationDTO {

    private Long id;

    private String name;

    private String classificationName;

    private String brandName;

    private String dosageFormName;
}

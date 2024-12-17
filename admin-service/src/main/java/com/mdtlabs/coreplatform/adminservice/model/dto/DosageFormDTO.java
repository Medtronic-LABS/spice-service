package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * <p>
 *     This class is an DTO represent Dosage Form fields.
 * </p>
 *
 * @author Premkalyan
 * @since Dec 09, 2024
 */
@Data
public class DosageFormDTO {

    private Long id;

    private String name;

    private int displayOrder;

}

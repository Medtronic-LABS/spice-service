package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * <p>
 *     This class is an DTO represent Medication Group fields.
 * </p>
 *
 * @author Jayarathinam
 */
@Data
public class MedicationGroupDTO {

    private Long id;

    private String name;

    private int displayOrder;

}

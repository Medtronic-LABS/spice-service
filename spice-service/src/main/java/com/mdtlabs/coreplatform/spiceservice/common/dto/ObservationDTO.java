package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Observation Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class ObservationDTO {

    private String encounterReference;

    private String patientReference;

    private Double weight;

    private String type;

    private Double systolic;

    private Double diastolic;

}



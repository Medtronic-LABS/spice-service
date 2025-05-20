package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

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

    private String patientReference;

    private Double weight;

    private Double height;

    private String type;

    private Double systolic;

    private int numberValue;

    private BirthHistoryDTO birthHistoryDTO;

    private Double bmi;

    private Date dateValue;

    private Double pulse;

    private Double diastolic;

    private String patientType;

    private String stringValue;

    private Double cd4;

    private Double cd4Percentage;

    EncounterDetailsDTO encounter;

}



package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Labour Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on April 24, 2024.
 */
@Data
public class LabourDTO {

    private String id;

    private Date dateAndTimeOfDelivery;

    private Date dateAndTimeOfLabourOnset;

    private String deliveryType;

    private String deliveryBy;

    private String deliveryAt;

    private String deliveryStatus;

    private Integer noOfNeoNates;

    private EncounterDetailsDTO encounter;

    private int visitNumber;

    private String patientReference;

    private String patientStatus;

}

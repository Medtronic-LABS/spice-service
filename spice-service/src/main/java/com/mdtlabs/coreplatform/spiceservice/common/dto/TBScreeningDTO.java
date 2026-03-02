package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 *     This is a DTO class for Screening Details.
 * <p>
 *
 * @author Premkalyan Sekar Created on Mar 04, 2025.
 */
@Data
public class TBScreeningDTO {

    private Long id;

    private String householdNo;

    private Long patientId;

    private String name;

    private Long villageId;

    private Boolean hasCough;

    private Boolean hasCoughLastedLonger;

    private Boolean hasNightSweats;

    private Boolean hasFever;

    private Boolean hasWeightLoss;

    private String houseHoldUUID;

    private Date dateOfOnset;
}
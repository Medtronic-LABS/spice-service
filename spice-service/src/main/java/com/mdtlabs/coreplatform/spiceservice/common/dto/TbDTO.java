package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for TB Details.
 * <p>
 *
 * @author jeyaharini.a Created on Feb 26, 2024.
 */

@Data
public class TbDTO {

    private Long id;

    private Long householdNo;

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

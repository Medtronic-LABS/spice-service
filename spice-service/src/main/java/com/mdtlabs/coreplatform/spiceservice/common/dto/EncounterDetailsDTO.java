package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Encounter Details entity.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class EncounterDetailsDTO {

    private String id;

    private String patientReference;

    private boolean referred;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private String householdId;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private String visitCount;

}

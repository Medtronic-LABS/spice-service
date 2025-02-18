package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * <p>
 *    This is a DTO class for Immunisation Request Details.
 * </p>
 *
 * @author Premkalyan Sekar Created on Feb 14, 2025.
 */
@Data
public class ImmunisationRequestDTO {

    private List<ImmunisationDTO> immunisationList;

    private EncounterDetailsDTO encounter;

    private String missedReason;
}
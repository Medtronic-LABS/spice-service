package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Request entity.
 * </p>
 *
 */
@Data
public class RequestDTO {

    private String villageName;

    private String patientId;

    private String patientStatus;

    private String assessmentType;

    private String ticketId;

    private ProvenanceDTO provenance;

}

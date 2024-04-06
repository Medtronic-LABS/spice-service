package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * <p>
 * This is a DTO class for Request entity.
 * </p>
 *
 */
@Data
public class RequestDTO {

    private String id;

    private List<String> villages;

    private String patientId;

    private String patientStatus;

    private String assessmentType;

    private String ticketId;

    private int skip;

    private int limit;

    private ProvenanceDTO provenance;

}

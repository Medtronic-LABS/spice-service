package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Provenance Details.
 * </p>
 *
 */
@Data
public class ProvenanceDTO {

    private String userId;

    private String organizationId;

    private Date createdDataTime;
}

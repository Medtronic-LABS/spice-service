package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Provenance Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 29, 2024.
 */
@Data
public class ProvenanceDTO {

    private String userId;

    private Long spiceUserId;

    private String organizationId;

    private Date modifiedDate;
}

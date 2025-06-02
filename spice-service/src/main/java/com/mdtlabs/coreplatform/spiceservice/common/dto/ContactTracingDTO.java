package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 *     This is a DTO class for Screening Details.
 * <p>
 *
 * @author Premkalyan Sekar Created on Mar 04, 2025.
 */
@Data
public class ContactTracingDTO {

    private String relationshipToIC;

    private String sleepLocation;

    private Boolean hasPreviouslyTreatedForTB;

    private String otherRelationshipIC;

}
package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for PatientRequest entity.
 * </p>
 *
 * @author Nanthinee sugumar Created on Feb 28, 2024.
 */
@Data
public class PatientRequestDTO {
    private String name;
    private String phoneNumber;
    private String idSystem;
    private String idCode;
    private String siteId;
    private String status;
    private String villageId;
    private String page;
    private String offset;
}


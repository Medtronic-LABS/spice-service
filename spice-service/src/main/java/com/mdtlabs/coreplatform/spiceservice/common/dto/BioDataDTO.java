package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * This DTO class for bio data details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class BioDataDTO {
    private String firstName;
    private String lastName;
    private String middleName;
    private String phoneNumber;
    private String identityType;
    private String phoneNumberCategory;
    private String landmark;
    private String identityValue;
}

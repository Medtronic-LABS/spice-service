package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * DTO for Cataract assessment details.
 */
@Data
public class CataractDTO {

    private CataractDetailsDTO cataract;

    private ReferralInformationDTO referralInformation;

    private NCDDTO ncd;
}


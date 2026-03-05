package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * DTO for ANC services and birth preparedness section.
 */
@Data
public class AncServicesBirthPreparednessDTO {

    private String facilityIdentifiedForDelivery;
    private String ancVisitsOtherProviders;
    private String ancFromMedicalDoctor;
    private String ultrasound;
}

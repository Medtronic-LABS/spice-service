package com.mdtlabs.coreplatform.spiceservice.common.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Mobile call-register contract for GET/POST {@code /call-register} (Spice v1.0).
 * {@code patientTrackId} is the RelatedPerson FHIR id ({@code memberId}).
 */
@Data
public class MobileCallRegisterDTO {

    private Long id;

    private String firstName;

    private String lastName;

    private String phoneNumber;

    @NotNull
    private Long patientTrackId;

    private Long unionId;

    @NotNull
    private String callType;
}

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

    /** FHIR encounter id from the follow-up list; links initiate to assessment-created rows. */
    private String encounterId;

    /** Upazila the Tele Counsellor selected; pins FHIR reads to that district's partition (request-only). */
    private Long upazilaId;
}

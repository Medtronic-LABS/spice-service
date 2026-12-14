package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Date;

/**
 * DTO for call register detail updates (Spice v1.0 PUT /call-register).
 */
@Data
public class CallRegisterDetailDTO {

    private Long callRegisterId;

    private String status;

    private Date callDate;

    private Double duration;

    private String reason;

    private String otherReason;

    /**
     * Mobile alias for {@link #reason} on successful call outcomes (refused visit).
     * Mapped into {@code reason} when {@code reason} is blank.
     */
    private String visitRejectReason;

    /**
     * Mobile alias for {@link #otherReason}.
     * Mapped into {@code otherReason} when {@code otherReason} is blank.
     */
    private String otherVisitRejectReason;

    /**
     * Mobile alias for {@link #reason} on unsuccessful call outcomes.
     * Mapped into {@code reason} when {@code reason} is blank.
     */
    private String unSuccessfulCallReason;

    private String patientStatus;

    private String latitude;

    private String longitude;

    private String visitedFacilityId;

    private String otherVisitedFacilityName;

    /**
     * Lombok generates {@code isWrongNumber()} for this boolean, which can make Jackson
     * bind the JSON key {@code isWrongNumber} instead of {@code wrongNumber}. Force both.
     */
    @JsonProperty("wrongNumber")
    @JsonAlias("isWrongNumber")
    private boolean wrongNumber;

    private String notes;

    private String callType;

    private Long followUpId;

    private Boolean isSynced;

    private Boolean isWillingToVisitUHC;

    private Long referenceId;

    private Long spiceUserId;

    /** Response only: attempt number of this call for the register (1 for the first call, 2 for the second, ...). */
    private Integer attempts;

    /**
     * Upazila the Tele Counsellor selected for the listed patient. Used on the Died path as a first hint
     * for the patient's FHIR partition; fhir-mapper verifies it and resolves the partition from the patient
     * itself when it is absent (older clients). Optional.
     */
    private Long upazilaId;
}

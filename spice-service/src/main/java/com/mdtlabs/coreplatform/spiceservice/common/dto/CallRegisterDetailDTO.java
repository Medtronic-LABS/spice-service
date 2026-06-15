package com.mdtlabs.coreplatform.spiceservice.common.dto;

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

    private String patientStatus;

    private String latitude;

    private String longitude;

    private String visitedFacilityId;

    private String otherVisitedFacilityName;

    private boolean wrongNumber;

    private String notes;

    private String callType;

    private Long followUpId;

    private Boolean isSynced;

    private Boolean isWillingToVisitUHC;

    private Long referenceId;

    private Long spiceUserId;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for follow up details information.
 * </p>
 *
 * @author Maria Antony Created on April 29, 2024.
 */
@Data
public class FollowUpDetailDTO {

    private Long id;

    private Long callRegisterId;

    private Date callDate;

    private Double duration;

    private CallStatus status;

    private String reason;

    private String otherReason;

    private String patientStatus;

    private Long attempts;

    private String latitude;

    private String longitude;

    private String visitedFacilityId;

    private String otherVisitedFacilityName;

    private boolean isInitiated;

    @JsonProperty("isWrongNumber")
    private Boolean isWrongNumber;

    private String callType;

    private Long followUpId;

    private Boolean isSynced;

    private Boolean isWillingToVisitUHC;

    private Long referenceId;

    private Long createdBy;

    private Long updatedBy;

    private Date createdAt;

    private Date updatedAt;

    @JsonProperty("isActive")
    private boolean isActive;

    @JsonProperty("isDeleted")
    private boolean isDeleted;

    private String calledByUserId;

    private String calledByUserFullName;

    private String calledByUserRole;

}

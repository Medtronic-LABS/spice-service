package com.mdtlabs.coreplatform.spiceservice.common.dto;

import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * <p>
 * This is a DTO class for follow up information.
 * </p>
 *
 * @author Maria Antony Created on April 29, 2024.
 */
@Data
public class FollowUpDTO {

    private Long id;

    private String householdId;

    private String memberId;

    private String patientId;

    private String encounterId;

    private String encounterName;

    private String encounterType;

    private String patientStatus;

    private String reason;

    private long attempts;

    private long visits;

    private long successfulAttempts;

    private long unsuccessfulAttempts;

    private String currentPatientStatus;

    private List<FollowUpDetailDTO> followUpDetails;

    private Boolean isCompleted;

    private AppointmentType type;

    private Boolean isWrongNumber;

    private Date nextVisitDate;

    private Date encounterDate;

    private String referredSiteId;

    private String villageId;

    private InteractionMode firstInteractionMode;

    private InteractionMode lastInteractionMode;

    private Long calledAt;

    private ProvenanceDTO provenance;

}

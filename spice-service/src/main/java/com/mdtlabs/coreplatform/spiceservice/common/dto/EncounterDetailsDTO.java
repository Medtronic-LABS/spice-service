package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Encounter Details entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class EncounterDetailsDTO {

    private String id;

    private String patientVisitId;

    private String patientReference;

    private boolean referred;

    private String patientId;

    private String patientStatus;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private String householdId;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private int visitNumber;

    private String visitId;

    private String villageId;

    private String shasthyaShebikaId;

    private String type;

    /** Pregnancy episode ID from mobile; groups ANC, PNC, PW Profile, Pregnancy Outcome for same pregnancy. */
    private String pregnancyEpisodeId;

    /** Clinical labels from mobile; stored on Encounter as FHIR extensions. */
    private List<String> customStatus;

    /**
     * UHIS-3826 (WB1-B8): the forms and versions this record was captured on; optional (null from older apps).
     */
    private List<FormVersionRefDTO> formVersions;
}

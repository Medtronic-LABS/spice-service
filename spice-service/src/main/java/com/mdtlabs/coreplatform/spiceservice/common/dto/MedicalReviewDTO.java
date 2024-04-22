package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * <p>
 * This is a DTO class for Medical Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class MedicalReviewDTO {

    private String id;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private List<String> obstetricExaminations;

    private String obstetricExaminationNotes;

    private String clinicalNotes;

    private String patientReference;

    private String patientId;

    private boolean referred;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private Double fundalHeight;

    private Double fetalHeartRate;

    private PregnancyDetailsDTO pregnancyDetails;

    private SummaryDTO summary;

    private List<String> pregnancyHistory;

    public EncounterDetailsDTO getEncounter() {
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setId(this.id);
        encounterDetailsDTO.setLatitude(this.latitude);
        encounterDetailsDTO.setLongitude(this.longitude);
        encounterDetailsDTO.setEndTime(this.endTime);
        encounterDetailsDTO.setStartTime(this.startTime);
        encounterDetailsDTO.setProvenance(this.provenance);
        encounterDetailsDTO.setReferred(this.referred);
        encounterDetailsDTO.setMemberId(this.memberId);
        encounterDetailsDTO.setPatientReference(this.patientReference);
        return encounterDetailsDTO;
    }
}

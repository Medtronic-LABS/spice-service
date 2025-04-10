package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

/**
 * <p>
 * This is a DTO class for Medical Review TB.
 * </p>
 *
 * @author Denisha J Created on Feb 09, 2025.
 */
@Data
public class MedicalReviewTBDTO {

    private String id;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private List<SystemicExaminationDTO> systemicExaminations;

    private List<String> comorbidities;

    private String comorbiditiesNotes;

    private String clinicalNotes;

    private String patientReference;

    private String patientId;

    private String presumptiveTbNo;

    private EncounterDetailsDTO encounter;
}

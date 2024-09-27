package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Diagnosis Details.
 * </p>
 *
 * @author Divya Created on Sep 09, 2024.
 */
@Data
public class ConfirmDiagnosisDTO {

    private String patientReference;

    List<DiagnosisDTO> confirmDiagnosis;

    private String diagnosisNotes;

    private ProvenanceDTO provenanceDTO;

}
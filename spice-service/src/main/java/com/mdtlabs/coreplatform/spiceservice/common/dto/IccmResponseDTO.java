package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * This is a response DTO class for under five years ICCM.
 * 
 * @author Karthick M created on Mar 15, 2024
 */
@Data
public class IccmResponseDTO {
    
    private String clinicalNotes;

    private String presentingcomplaints;

    private List<String> systemicExamination;

    private String systemicExaminationNotes;

    private List<DiagnosisDTO.DiseaseDTO> diagnosis;

    private Map<String, Object> examination;

    private Map<String, Object> signs;
    
}

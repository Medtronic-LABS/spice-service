package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * DTO for ANC assessment (current payload only, no legacy fields).
 */
@Data
public class AncDTO {

    private VaccinationAndSupplementsDTO vaccinationAndSupplements;
    private DangerSignsRiskIdentificationDTO dangerSignsRiskIdentification;
    private MedicalHistoryPhysicalExaminationDTO medicalHistoryPhysicalExamination;
    private PointOfCareInvestigationsDTO pointOfCareInvestigations;
    private AncServicesBirthPreparednessDTO ancServicesBirthPreparedness;
    private String bmiCategory;
    private Integer visitNo;
    private AncSummaryDTO summary;
}

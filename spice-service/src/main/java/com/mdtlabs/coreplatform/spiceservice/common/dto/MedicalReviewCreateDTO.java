package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

/**
 * <p>
 * Combined request DTO for the NCD medical-review create flow. A single call
 * persists the patient's blood pressure, blood glucose, investigations,
 * prescription and confirm-diagnosis details, finalizes the medical review
 * and schedules the next review.
 * </p>
 *
 * <p>
 * The FHIR identity fields ({@code memberReference}, {@code patientReference},
 * {@code encounterReference}, {@code assessmentOrganizationId},
 * {@code provenance}) are propagated down into each sub-section before the
 * corresponding service is invoked, so the nested payloads do not need to
 * repeat them.
 * </p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalReviewCreateDTO {

    private String memberReference;

    private String patientReference;

    private String encounterReference;

    private String assessmentOrganizationId;

    private String villageId;

    private Boolean isPregnant;

    /**
     * Optional. When the mobile app does not send provenance, it is derived
     * server-side from the authenticated user context (see
     * {@code MedicalReviewServiceImpl#resolveProvenance}).
     */
    private ProvenanceDTO provenance;

    private BpLogDTO bpLog;

    private List<MedicalReviewGlucoseLogDTO> glucoseLog;

    private List<MedicalReviewLabTestDTO> labTest;

    private MedicalReviewPrescriptionDTO prescription;

    private MedicalReviewSymptomsLogDTO symptomsLog;

    private List<ConfirmDiagnosisDTO> confirmDiagnosis;

    private Date nextMedicalReviewDate;

    private String patientStatus;

    /**
     * Optional CVD risk level from the medical-review form (e.g. "Low risk").
     * Persisted as a standalone vital Observation on the NCD medical-review encounter
     * (not as part of {@code bpLog}).
     */
    private String cvdRiskLevel;

    /**
     * Optional CVD risk score percentage from the medical-review form.
     * Persisted as a standalone vital Observation on the NCD medical-review encounter
     * (not as part of {@code bpLog}).
     */
    private Double cvdRiskScore;

    /**
     * Optional display string for CVD risk (e.g. "6% - Low risk").
     * Persisted as a standalone vital Observation on the NCD medical-review encounter
     * (not as part of {@code bpLog}).
     */
    private String cvdRiskScoreDisplay;

}

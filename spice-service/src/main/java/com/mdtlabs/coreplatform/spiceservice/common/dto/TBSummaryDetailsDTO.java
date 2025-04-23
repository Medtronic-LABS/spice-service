package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for TB Summary Details.
 * </p>
 *
 * @author Denisha J Created on Feb 06, 2025.
 */
@Data
public class TBSummaryDetailsDTO {
    private String id;

    private List<String> presentingComplaints;

    private TbDTO tbSummary;

    private String presentingComplaintsNotes;

    private List<SystemicExaminationDTO> systemicExaminations;

    private List<String> comorbidities;

    private String comorbiditiesNotes;

    private String clinicalNotes;

    private Date lastReviewDate;

    private List<DiseaseDTO> diagnosis;

    private String patientStatus;

    private List<PrescriptionDTO> prescriptions;

    private List<LabTestDTO> investigations;

    private String tbInvestigationStatus;

    private List<Map<String, String>> summaryStatus;
}

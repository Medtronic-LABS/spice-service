package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for HIV Medical Review Summary entity.
 * </p>
 *
 * @author Jayarathinam Created on May 10, 2025.
 */
@Data
public class HIVMedicalReviewSummaryDTO {

    private String id;

    private String patientStatus;

    private List<DiagnosisDTO.DiseaseDTO> diagnosis;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private Map<String,String> systemicExaminations;

    private List<String> obstetricExaminations;

    private String obstetricExaminationNotes;

    private List<String> comorbiditiesCoinfections;

    private String comorbiditiesCoinfectionsNotes;

    private List<PrescriptionDTO> prescriptions;

    private List<LabTestDTO> investigations;

    private List<Map<String, String>> summaryStatus;

    private String clinicalNotes;

    private Integer ancVisitNumber;

    private String emtctVisitStatus;

}

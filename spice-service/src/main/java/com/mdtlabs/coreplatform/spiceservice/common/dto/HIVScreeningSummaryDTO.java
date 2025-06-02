package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for HIV Screening Summary entity.
 * </p>
 *
 * @author Jayarathinam Created on May 10, 2025.
 */
@Data
public class HIVScreeningSummaryDTO {

    private String id;

    private Map<String, List<String>> eligibilities;

    private String otherPopulationType;

    private String a1TestResult;

    private String a2TestResult;

    private String a3TestResult;

    private String entryPoint;

    private String otherEntryPoint;

    private String hivSyphilisDuoTest;

    private String hbsAGTest;

    private List<DiagnosisDTO.DiseaseDTO> diagnosis;

    private List<Map<String, String>> summaryStatus;

    private String clinicalNotes;

    private List<PrescriptionDTO> prescriptions;

    private List<LabTestDTO> investigations;

    private String patientStatus;

}

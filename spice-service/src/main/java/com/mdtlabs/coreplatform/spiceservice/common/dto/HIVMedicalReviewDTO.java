package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for HIV Medical Review entity.
 * </p>
 *
 * @author Jayarathinam Created on May 10, 2025.
 */
@Data
public class HIVMedicalReviewDTO {

    private String id;

    private String clinicalStage;

    private String cd4;

    private Double weight;

    private Double height;

    private HIVStatusDTO hivStatus;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private Map<String, String> systemicExaminations;

    private List<String> obstetricExaminations;

    private Double fundalHeight;

    private Double fetalHeartRate;

    private String obstetricExaminationNotes;

    private List<String> comorbiditiesCoinfections;

    private String comorbiditiesCoinfectionsNotes;

    private OpportunisticInfectionsDTO opportunisticInfections;

    private PregnancyAncDetailsDTO pregnancyDetails;

    private String medicalReviewType;

    private String artCode;

    private int ancRegNumber;

    private String emtctVisitStatus;

    private String clinicalNotes;

    private EncounterDetailsDTO encounter;

}

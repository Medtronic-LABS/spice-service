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

    private HIVStatusDTO hivStatusDTO;

    private List<String> presentingComplaints;

    private Map<String, String> systemicExaminations;

    private List<String> comorbiditiesCoinfections;

    private OpportunisticInfectionsDTO opportunisticInfectionsDTO;

    private Boolean isHivTestedPositive;

    private String medicalReviewType;

    private String artCode;

    private EncounterDetailsDTO encounter;

}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for GeneralMedicalReviewSummary Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Mar 20, 2024.
 */
@Data
public class GeneralMedicalReviewSummaryDTO {

    private String medicalSupplies;

    private String cost;

    private Date nextVisitDate;

    private String patientStatus;

    private ProvenanceDTO provenanceDTO;

}

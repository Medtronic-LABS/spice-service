package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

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

    private List<String> systemicExaminations;

    private String systemicExaminationNotes;

    private List<String> comorbidities;

    private String memberId;

    private String clinicalNotes;

    private Date lastReviewDate;

    private List<PrescriptionDTO> prescriptions;

    private List<LabTestDTO> investigations;
}

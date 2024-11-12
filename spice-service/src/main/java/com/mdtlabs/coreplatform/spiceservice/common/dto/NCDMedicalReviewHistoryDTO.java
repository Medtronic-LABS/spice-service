package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * This is a DTO class for Patient summary history.
 *
 * @author Divya S created on Oct 15, 2024
 */
@Data
public class NCDMedicalReviewHistoryDTO {

    private String patientVisitId;

    private List<Map<String, Object>> history = new ArrayList<>();

    private MedicalReviewSummaryDTO medicalReview = new MedicalReviewSummaryDTO();

    @Data
    public static class MedicalReviewSummaryDTO {

        private LinkedHashSet<String> physicalExams = new LinkedHashSet<>();

        private LinkedHashSet<String> complaints = new LinkedHashSet<>();

        private LinkedHashSet<String> notes = new LinkedHashSet<>();

        private LinkedHashSet<String> prescriptions = new LinkedHashSet<>();

        private LinkedHashSet<String> investigations = new LinkedHashSet<>();

    }
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

        private Set<String> physicalExams = new LinkedHashSet<>();

        private Set<String> complaints = new LinkedHashSet<>();

        private Set<String> notes = new LinkedHashSet<>();

        private Set<String> prescriptions = new LinkedHashSet<>();

        private Set<String> investigations = new LinkedHashSet<>();

    }
}

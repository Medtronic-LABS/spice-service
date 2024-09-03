package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class MentalHealthStatus {

    private String id;

    private String status;

    private String mentalHealthDisorder;

    private String comments;

    private String yearOfDiagnosis;
}

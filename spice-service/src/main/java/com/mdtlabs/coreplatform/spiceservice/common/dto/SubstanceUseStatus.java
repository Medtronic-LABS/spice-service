package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class SubstanceUseStatus {

    private String id;

    private String status;

    private String substanceUseDisorder;

    private String comments;

    private String yearOfDiagnosis;
}

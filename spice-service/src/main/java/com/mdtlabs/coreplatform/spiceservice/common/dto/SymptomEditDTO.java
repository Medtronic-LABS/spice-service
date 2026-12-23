package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/** UHIS-3249: what an admin may change on a symptom. Fields left null are not changed. */
@Data
public class SymptomEditDTO {
    private Long displayOrder;
    private Map<String, String> displayValues;
}

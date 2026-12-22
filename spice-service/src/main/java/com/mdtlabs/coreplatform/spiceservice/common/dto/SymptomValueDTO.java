package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/** UHIS-3249: a symptom as the admin screen sees it. The name and key are read-only. */
@Data
public class SymptomValueDTO {
    private Long id;
    private String type;
    /** Fixed: the risk and assessment logic compares it to strings such as "No symptoms" and "Other". */
    private String name;
    private String value;
    private Long displayOrder;
    private Map<String, String> displayValues;
}

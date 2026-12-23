package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/**
 * UHIS-3247: a list value as the admin screen sees it: any value of a category, active or not.
 */
@Data
public class MetaValueDTO {
    private Long id;
    private String category;
    /** Default label, shown when a culture has no label of its own. */
    private String name;
    /** The key stored in records. Never changes after the value is created. */
    private String value;
    private Integer displayOrder;
    private boolean active;
    /** Label per culture code. */
    private Map<String, String> displayValues;
}

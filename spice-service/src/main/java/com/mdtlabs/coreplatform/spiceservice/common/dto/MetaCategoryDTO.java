package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** UHIS-3247: a list value category with how many values it has and how many are active. */
@Data
@AllArgsConstructor
public class MetaCategoryDTO {
    private String category;
    private long total;
    private long active;
}

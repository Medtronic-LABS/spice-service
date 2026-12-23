package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * UHIS-3247: create or edit a list value. On create {@code category} and {@code value} are required; on edit
 * they are ignored (a value never moves category and its key never changes). Fields left null are not changed.
 */
@Data
public class MetaValueRequestDTO {
    private String category;
    private String value;
    @NotBlank
    private String name;
    private Integer displayOrder;
    private Boolean active;
    private Map<String, String> displayValues;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * One enabled main-tab item of a menu. Its position in the list is its order.
 */
@Data
public class MenuItemUpdateDTO {

    @NotBlank
    private String name;

    /** Label in the default language, stored in the {@code menu} column. */
    @NotBlank
    private String displayValue;

    /** Label per culture code, stored in {@code json_display_values}; a culture without one falls back to {@link #displayValue}. */
    private Map<String, String> labels;
}

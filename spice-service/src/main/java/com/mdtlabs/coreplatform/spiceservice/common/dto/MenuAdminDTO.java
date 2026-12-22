package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * UHIS-3210: a stored menu as the admin screen needs it: what is on, and what can be turned on.
 */
@Data
public class MenuAdminDTO {

    private Long id;
    private String roleName;
    private Long countryId;
    private String appType;
    /** Enabled items in order. {@code displayValue} is the default label. */
    private List<Map<String, Object>> items;
    /** Label lists per culture code, as stored in {@code json_display_values}. */
    private Map<String, List<Map<String, Object>>> labelsByCulture;
    private List<String> allowedItems;
}

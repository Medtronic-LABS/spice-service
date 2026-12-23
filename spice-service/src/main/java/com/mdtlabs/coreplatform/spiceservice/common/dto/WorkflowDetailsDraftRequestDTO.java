package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAnySetter;

import lombok.Data;

/**
 * UHIS-3821 (WB1-B3), UHIS-3822 (WB1-B4): saves a workflow's details into its draft. {@code displayName} is the tile name in each
 * language ({@code {"en": "Antenatal care", "bn": "..."}}); blank means the app keeps its own name.
 * {@code baseVersion} is the live version the admin started from.
 */
@Data
public class WorkflowDetailsDraftRequestDTO {

    private Map<String, String> displayName;
    /**
     * UHIS-3822: the age lines, {@code {"lower": {"op": ">=", "value": 15}, "upper": {"op": "<=", "value": 55}}} (years);
     * null keeps the working ones.
     */
    private Map<String, Object> eligibility;
    private Integer baseVersion;
    /**
     * PRD V1 AC-03: any other field (e.g. a gender or a new criterion) is kept here so the save is refused with 422
     * instead of being silently ignored.
     */
    private Map<String, Object> others = new LinkedHashMap<>();

    @JsonAnySetter
    public void other(String name, Object value) {
        others.put(name, value);
    }
}

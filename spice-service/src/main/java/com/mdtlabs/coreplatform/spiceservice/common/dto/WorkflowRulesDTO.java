package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** UHIS-3410: a workflow's editable rules: what is stored, and the defaults the app uses for a rule not stored. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowRulesDTO {
    private String workflow;
    private Map<String, Object> rules;
    private Map<String, Object> defaults;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/** UHIS-3410: the rules an admin saves for one workflow. */
@Data
public class WorkflowRulesEditDTO {
    private Map<String, Object> rules;
}

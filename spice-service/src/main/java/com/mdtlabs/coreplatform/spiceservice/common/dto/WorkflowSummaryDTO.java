package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/** UHIS-3828 (WB1-B10): one row of the Workflow Builder's workflow list. */
@Data
public class WorkflowSummaryDTO {

    private String key;
    private String name;
    /** The live version, shown as "v7". */
    private int version;
    /** True when there are unpublished changes. */
    private boolean hasDraft;
    /** The last draft save, or else the live version's publish. */
    private String updatedAt;
    /** Who made that change; null for version 1 and for a change made outside the builder. */
    private Long updatedBy;
    private String updatedByName;
    /** The clinical forms the workflow is made of. */
    private List<String> formTypes;
}

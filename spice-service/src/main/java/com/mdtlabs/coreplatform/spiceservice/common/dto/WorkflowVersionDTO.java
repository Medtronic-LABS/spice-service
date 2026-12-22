package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/** UHIS-3819 (WB1-B1): one published version of a workflow, as the History drawer shows it. */
@Data
public class WorkflowVersionDTO {

    private String key;
    private int version;
    /** PUBLISHED (live) or ARCHIVED. */
    private String status;
    /** The version of each of the workflow's forms in this workflow version. */
    private Map<String, Integer> formVersions;
    private List<String> changes;
    /** Null for version 1 and for a change made outside the builder. */
    private Long publishedBy;
    private String publishedByName;
    private String publishedAt;
}

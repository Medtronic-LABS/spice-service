package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * UHIS-3819 (WB1-B1): a workflow as the builder edits it. {@code forms} hold the working copy of each form (the
 * draft when there is one, else the live version). {@code draftVersion} is the version the draft becomes when
 * published; null when there is no draft. {@code changes} lists what the draft changes against the live version.
 */
@Data
public class WorkflowDraftDTO {

    private String key;
    private String name;
    private int liveVersion;
    private boolean hasDraft;
    private Integer draftVersion;
    private List<String> changes;
    /** Errors in the draft that block publishing, each with its path (UHIS-3820). Empty when it can be published. */
    private List<PolicyProblem> problems;
    /** Shown before publishing but never block, for example how many Bangla texts are missing. */
    private List<String> warnings;
    /** The edit policy the server enforces (for example "v1"). */
    private String editPolicy;
    /** The language the builder translates into, from the {@code culture} table: its code (e.g. bn) and name. */
    private String languageCode;
    private String languageName;
    /** UHIS-3821: the working display name (the draft's, else the live one), keyed by language code: {@code {"en": ..., "bn": ...}}. */
    private Map<String, String> displayName;
    /** The live display name. */
    private Map<String, String> liveDisplayName;
    /** False for a workflow that is not a tile in the app (the registrations): it has no display name. */
    private boolean displayNameEditable;
    /** UHIS-3822: the age lines as in the draft ({@code lower}/{@code upper}, each {@code {op, value}} in years). */
    private Map<String, Object> eligibility;
    /** UHIS-3822: the age lines that are live. */
    private Map<String, Object> liveEligibility;
    /** False when the workflow has no age criteria that V1 can change (registrations, Child health visit). */
    private boolean eligibilityEditable;
    /** The gender the criteria are for ("Female"), or null for any gender; shown locked. */
    private String eligibilityGender;
    /** The workflow that shares the same age rule on the phone (ANC ↔ PNC), or null. */
    private String eligibilitySharedWith;
    /** The PRD's read-back of the working criteria. */
    private String eligibilitySummary;
    private Long updatedBy;
    private String updatedByName;
    private String updatedAt;
    private List<Form> forms;

    /** One form of the workflow. Send {@code draftHash} back when saving, so a change by someone else is noticed. */
    @Data
    public static class Form {
        private String formType;
        private int liveFormVersion;
        private boolean hasDraft;
        private String draftHash;
        private String formInput;
    }
}

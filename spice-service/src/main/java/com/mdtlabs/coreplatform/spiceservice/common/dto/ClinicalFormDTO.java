package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/** UHIS-3402: a clinical form as the admin screen sees it. The list leaves {@code formInput} out. */
@Data
public class ClinicalFormDTO {
    private Long id;
    /** The key the app and static data use, for example {@code anc} or {@code pwProfile}. Never changes. */
    private String formType;
    /** Name of the clinical workflow the form belongs to; null for forms that belong to none (registration). */
    private String workflowName;
    /** Whether the form's workflow is switched on; null for a form that belongs to no workflow (registration). */
    private Boolean workflowActive;
    /** Role codes that get the workflow's tile on the handset, from its manifest; empty when there is no manifest. */
    private List<String> tileRoles;
    /** When an admin last saved the form (ISO 8601); null until an admin has saved it. */
    private String lastEditedAt;
    /** Number of fields (headers excluded). */
    private Integer fieldCount;
    /** The form JSON ({"formLayout": [...]}); only returned when one form is read. */
    private String formInput;
}

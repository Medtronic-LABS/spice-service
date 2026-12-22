package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;
import lombok.EqualsAndHashCode;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

/**
 * UHIS-3819 (WB1-B1): one version of a whole workflow in the builder (for example ANC v4). It names the version of
 * each of the workflow's forms ({@code {"anc": 3, "rmnch_anc_summary": 1}}), the workflow's details (UHIS-3821:
 * display name; UHIS-3822: eligibility; UHIS-3823: reviewed translations), what changed, and who published it when.
 * Exactly one per workflow is {@link #STATUS_PUBLISHED}; older ones are {@link #STATUS_ARCHIVED} and never change.
 * At most one is a {@link #STATUS_DRAFT}: the unpublished details, with no version number until published.
 * <p>
 * Not a table of its own: stored as a {@code form_definition} row by {@code WorkflowVersionStore}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class WorkflowVersion extends BaseEntity {

    public static final String STATUS_PUBLISHED = FormDefinition.STATUS_PUBLISHED;
    public static final String STATUS_ARCHIVED = FormDefinition.STATUS_ARCHIVED;
    public static final String STATUS_DRAFT = FormDefinition.STATUS_DRAFT;

    /** The builder key, the same as the admin portal's (for example {@code anc}, {@code pw-registration}). */
    private String workflowKey;

    /** Null on the draft. */
    private Integer version;

    private String status;

    private Map<String, Integer> formVersions;

    /** {@code {"displayName": {"en": "...", "bn": "..."}, "eligibility": [...], "translationReviewed": {...}}}. */
    // Saved as JSON by WorkflowVersionStore, never Java-serialized.
    @SuppressWarnings("java:S1948")
    private Map<String, Object> details = new LinkedHashMap<>();

    private List<String> changes;

    private Long publishedBy;

    private Date publishedAt;

    /** The row's optimistic lock as read; a save or delete of a row changed since then is refused. */
    private Long lockVersion;
}

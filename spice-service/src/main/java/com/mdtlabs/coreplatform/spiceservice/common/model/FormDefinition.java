package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import lombok.Data;
import lombok.EqualsAndHashCode;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

/**
 * UHIS-3819 (WB1-B1): one version of one clinical form. The table was created empty in Phase 1 (UHIS-3238).
 * <p>
 * A form has at most one {@link #STATUS_DRAFT} row (what an admin is editing; phones never get it), exactly one
 * {@link #STATUS_PUBLISHED} row (equal to {@code form_meta}, so what phones get) and any number of
 * {@link #STATUS_ARCHIVED} rows (older published versions, kept for history and rollback). The database enforces
 * the "at most one draft" and "exactly one published" rules (V2026_12_08_000).
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "form_definition")
public class FormDefinition extends BaseEntity {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_ARCHIVED = "ARCHIVED";

    @Column(name = "form_type", nullable = false)
    private String formType;

    @Column(name = "clinical_workflow_id")
    private Long clinicalWorkflowId;

    @Column(name = "country_id")
    private Long countryId;

    /** The form's own version number; a draft gets its number when it is published. */
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "form_input")
    private String formInput;

    /** SHA-256 of the form JSON without its {@code time} stamp. */
    @Column(name = "hash")
    private String hash;

    @Column(name = "published_by")
    private Long publishedBy;

    @Column(name = "published_at")
    private Date publishedAt;

    /**
     * Optimistic lock: a save or publish that read this row before someone else changed it is refused instead of
     * overwriting (for example a stale save turning a just-published row back into a draft).
     */
    @Version
    @Column(name = "lock_version", nullable = false)
    private Long lockVersion;
}

package com.mdtlabs.coreplatform.adminservice.model.entity;

import org.hibernate.annotations.Immutable;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Read-only view of the workflow manifest that spice-service owns, for its {@code linkedItems} block. The jsonb column is
 * read as its JSON text (FacilityWorkflowItemService parses it), so the entity holds only serializable values.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Immutable
@Table(name = "clinical_workflow_manifest")
public class WorkflowManifest extends BaseEntity {

    @Column(name = "clinical_workflow_id")
    private Long clinicalWorkflowId;

    @Column(name = "manifest", columnDefinition = "jsonb", insertable = false, updatable = false)
    private String manifest;
}

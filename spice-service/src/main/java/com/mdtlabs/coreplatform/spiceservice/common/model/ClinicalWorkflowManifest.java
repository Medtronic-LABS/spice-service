package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * What a clinical workflow owns on the handset (tile, dashboard cards, list filters, roles per surface).
 * Kept apart from {@code ClinicalWorkflow}, which lives in common-service.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = TableConstants.TABLE_CLINICAL_WORKFLOW_MANIFEST)
public class ClinicalWorkflowManifest extends BaseEntity {

    @Column(name = "clinical_workflow_id")
    private Long clinicalWorkflowId;

    // Stored as jsonb by Hibernate (Jackson), never Java-serialized.
    @SuppressWarnings("java:S1948")
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "manifest", columnDefinition = "jsonb")
    private Map<String, Object> manifest;

    @Column(name = "manifest_version")
    private Integer manifestVersion;
}

package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.List;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

/**
 * Workflow Builder V1: one workflow of the admin portal's Workflows screen (table {@code workflow_catalog}, created and
 * seeded with Bangladesh's list by user-service V2026_12_16_103). Each country has its own server and its own rows.
 * Only the builder reads it, through {@code WorkflowCatalog}, which checks the rows; phones never do. The columns are
 * described in that migration.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "workflow_catalog")
public class WorkflowCatalogRow extends BaseEntity {

    /** Links the workflow to its versions: never change it. */
    @Column(name = "workflow_key", nullable = false)
    private String workflowKey;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    @Column(name = "form_types", columnDefinition = "varchar[]", nullable = false)
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> formTypes;

    @Column(name = "view_only_forms", columnDefinition = "varchar[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> viewOnlyForms;

    @Column(name = "view_only_sections", columnDefinition = "varchar[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> viewOnlySections;

    @Column(name = "shown_as")
    private String shownAs;

    @Column(name = "tile_manifest")
    private String tileManifest;

    @Column(name = "tile_label")
    private String tileLabel;

    /** Step 2's visit tabs in order: {@code [{"key": "FIRST", "name": "ANC 1st visit"}, ...]}. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "visit_tabs", columnDefinition = "jsonb")
    private List<Map<String, String>> visitTabs;

    @Column(name = "age_clinical_workflow")
    private String ageClinicalWorkflow;

    @Column(name = "age_sub_module")
    private String ageSubModule;

    @Column(name = "app_rules", columnDefinition = "varchar[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> appRules;

    @Column(name = "app_inputs", columnDefinition = "varchar[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> appInputs;
}

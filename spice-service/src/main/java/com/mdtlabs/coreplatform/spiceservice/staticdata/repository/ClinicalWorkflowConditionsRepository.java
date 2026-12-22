package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;

/**
 * UHIS-3822 (WB1-B4): reads and writes the eligibility rules ({@code clinical_workflow.conditions}) of a clinical
 * workflow, by its workflow name. The rules are read as stored, as JSON text: the entity's getter may swap them for a
 * translated copy, and the builder must never write that copy back.
 */
@Repository
public interface ClinicalWorkflowConditionsRepository extends org.springframework.data.repository.Repository<FormDefinition, Long> {

    @Query(value = "SELECT CAST(conditions AS text) FROM clinical_workflow WHERE workflow_name = :workflowName"
            + " AND is_deleted = false AND is_active = true", nativeQuery = true)
    List<String> conditionsOf(@Param("workflowName") String workflowName);

    @Modifying
    @Query(value = "UPDATE clinical_workflow SET conditions = CAST(:conditions AS jsonb), updated_by = :userId,"
            + " updated_at = now() WHERE workflow_name = :workflowName AND is_deleted = false AND is_active = true",
            nativeQuery = true)
    int updateConditions(@Param("workflowName") String workflowName, @Param("conditions") String conditions,
                         @Param("userId") Long userId);
}

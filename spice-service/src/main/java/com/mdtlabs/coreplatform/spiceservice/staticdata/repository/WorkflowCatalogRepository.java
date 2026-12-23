package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowCatalogRow;

/** The builder's workflows (table {@code workflow_catalog}). */
@Repository
public interface WorkflowCatalogRepository extends JpaRepository<WorkflowCatalogRow, Long> {

    /** The workflows shown on the Workflows screen, in their order. */
    List<WorkflowCatalogRow> findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrderAscIdAsc();
}

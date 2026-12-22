package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.entity.WorkflowManifest;

/** Read access to {@link WorkflowManifest}. */
@Repository
public interface WorkflowManifestRepository extends JpaRepository<WorkflowManifest, Long> {

    List<WorkflowManifest> findByIsDeletedFalseAndIsActiveTrueOrderByClinicalWorkflowId();
}

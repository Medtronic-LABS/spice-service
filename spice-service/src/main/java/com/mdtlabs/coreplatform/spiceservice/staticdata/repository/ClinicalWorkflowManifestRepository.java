package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;

/**
 * Database access for {@link ClinicalWorkflowManifest}.
 */
@Repository
public interface ClinicalWorkflowManifestRepository extends JpaRepository<ClinicalWorkflowManifest, Long> {

    List<ClinicalWorkflowManifest> findByClinicalWorkflowIdInAndIsDeletedFalseAndIsActiveTrue(
            Collection<Long> clinicalWorkflowIds);

    List<ClinicalWorkflowManifest> findByIsDeletedFalseAndIsActiveTrue();
}

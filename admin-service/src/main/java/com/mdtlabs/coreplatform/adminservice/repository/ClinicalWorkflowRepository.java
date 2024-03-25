package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;

@Repository
public interface ClinicalWorkflowRepository extends JpaRepository<ClinicalWorkflow, Long> {

    String WORKFLOW_LIST = "FROM ClinicalWorkflow"
    + " AS workflow WHERE workflow.countryId = :countryId"
    + " AND workflow.isDeleted=false AND workflow.isActive=true AND workflow.moduleType is not null "
    + " AND (COALESCE(:searchTerm) IS NULL OR lower(workflow.name) "
    + " LIKE CONCAT('%',lower(CAST(:searchTerm AS text)),'%')) order by updatedAt";

    boolean existsByNameIgnoreCaseAndCountryIdAndIsDeletedFalse(String name, Long countryId);

    ClinicalWorkflow findByIdAndIsDeletedFalse(Long id);

    List<ClinicalWorkflow> findByModuleType(String moduleType);

    List<ClinicalWorkflow> findByIdInAndIsDeletedFalse(List<Long> workflowIds);

    @Query(value = WORKFLOW_LIST)
    public Page<ClinicalWorkflow> getAccountWorkflows(@Param("countryId") long countryId,
        @Param("searchTerm") String searchTerm, Pageable pageable);
    
}

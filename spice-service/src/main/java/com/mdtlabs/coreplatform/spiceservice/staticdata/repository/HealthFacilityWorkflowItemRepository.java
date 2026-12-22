package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.HealthFacilityWorkflowItem;

/** Database access for {@link HealthFacilityWorkflowItem}. */
@Repository
public interface HealthFacilityWorkflowItemRepository extends JpaRepository<HealthFacilityWorkflowItem, Long> {

    HealthFacilityWorkflowItem findByHealthFacilityId(Long healthFacilityId);

    /** The clinical and customized workflows ticked for a facility (Health Facility › Workflows Involved). */
    @Query(value = "SELECT clinical_workflow_id FROM health_facility_clinical_workflow WHERE health_facility_id = :id"
            + " UNION SELECT customized_workflow_id FROM health_facility_customized_workflow WHERE health_facility_id = :id",
            nativeQuery = true)
    Set<Long> findWorkflowIdsOfFacility(@Param("id") Long healthFacilityId);
}

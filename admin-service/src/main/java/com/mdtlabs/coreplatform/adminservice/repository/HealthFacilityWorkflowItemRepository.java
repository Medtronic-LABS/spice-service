package com.mdtlabs.coreplatform.adminservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.entity.HealthFacilityWorkflowItem;

/** Database access for {@link HealthFacilityWorkflowItem}. */
@Repository
public interface HealthFacilityWorkflowItemRepository extends JpaRepository<HealthFacilityWorkflowItem, Long> {

    HealthFacilityWorkflowItem findByHealthFacilityId(Long healthFacilityId);
}

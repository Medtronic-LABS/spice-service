package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** UHIS-3825: the KPIs and service recipients unchecked at a facility. Written by admin-service; only read here. */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "health_facility_workflow_item")
public class HealthFacilityWorkflowItem extends BaseEntity {

    @Column(name = "health_facility_id")
    private Long healthFacilityId;

    /** Keys of the unchecked items; everything else is on. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "unselected_items", columnDefinition = "jsonb")
    private List<String> unselectedItems;
}

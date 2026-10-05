package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.List;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.TenantBaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = TableConstants.HOUSEHOLD)
public class Household extends TenantBaseEntity {

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.VILLAGE_ID)
    private Integer villageId;

    @Column(name = FieldConstants.NO_OF_PEOPLE)
    private Integer noOfPeople;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = FieldConstants.HOUSEHOLD_ID)
    private List<HouseholdMember> householdMembers;
}

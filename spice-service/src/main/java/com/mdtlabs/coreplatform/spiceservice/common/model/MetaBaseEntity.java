package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Map;


import com.mdtlabs.coreplatform.commonservice.common.FieldConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Data;
import lombok.EqualsAndHashCode;

/*
 * THis is mapped super class entity for meta entites
 * 
 * @author Karthick M Created on Jul 13, 2024.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@MappedSuperclass
public class MetaBaseEntity extends BaseEntity {

    @Column(name = FieldConstants.DISPLAY_VALUES) 
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> displayValues;
    
}

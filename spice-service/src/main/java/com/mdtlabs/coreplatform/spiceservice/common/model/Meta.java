package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.List;
import java.util.Map;

import org.hibernate.annotations.Type;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * <p>
 * This is a entity class for  Meta Details.
 * </p>
 *
 * @author Nandhakumar Created on Apr 05, 2024.
 */
@Data
@Entity
@Table(name = TableConstants.TABLE_META)
public class Meta {

    private static final long serialVersionUID = 4174505913611242103L;

    @Id
    @Column(name = com.mdtlabs.coreplatform.commonservice.common.FieldConstants.ID)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.DISPLAY_ORDER)
    private Integer displayOrder;

    @Column(name = FieldConstants.TYPE)
    private String type;

    @Column(name = FieldConstants.VALUE)
    private String value;

    @Column(name = FieldConstants.CATEGORY)
    private String category;

    @Column(name = FieldConstants.DESCRIPTION)
    private String description;

    @Column(name = com.mdtlabs.coreplatform.commonservice.common.FieldConstants.IS_ACTIVE)
    private boolean isActive = true;

    @Column(name = com.mdtlabs.coreplatform.commonservice.common.FieldConstants.IS_DELETED)
    private boolean isDeleted = false;

}

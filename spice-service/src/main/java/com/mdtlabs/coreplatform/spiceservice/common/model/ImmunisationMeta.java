package com.mdtlabs.coreplatform.spiceservice.common.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

/**
 * <p>
 *    The entity class represents the Immunisation Meta Table.
 * </p>
 *
 * @author Premkalyan Sekar Created on Feb 14, 2025.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = TableConstants.TABLE_IMMUNISATION_META)
public class ImmunisationMeta extends BaseEntity {

    @Column(name = FieldConstants.NAME)
    private String vaccineName;

    @Column(name = FieldConstants.DISPLAY_ORDER)
    private Integer displayOrder;

    @Column(name = FieldConstants.TYPE)
    private String type;

    @Column(name = FieldConstants.VALUE)
    private Integer value;

    @Column(name = FieldConstants.DOSE_CLOSURE_WEEKS)
    private Integer doseClosureWeeks;

    @Column(name = FieldConstants.CATEGORY)
    private String category;

    @Column(name = FieldConstants.VACCINE_ORDER)
    private Integer vaccineOrder;
}

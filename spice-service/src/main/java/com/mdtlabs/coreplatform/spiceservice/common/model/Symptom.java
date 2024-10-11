package com.mdtlabs.coreplatform.spiceservice.common.model;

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
 * This is entity class for symptom.
 */
@Entity
@Data
@Table(name = TableConstants.TABLE_SYMPTOMS)
public class Symptom extends BaseEntity {


    @Id
    @Column(name = FieldConstants.ID)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.TYPE)
    private String type;

    @Column(name = FieldConstants.DISPLAY_ORDER)
    private Long displayOrder;

    @Column(name = FieldConstants.CATEGORY)
    private String category;

    @Column(name = FieldConstants.DISEASE_TYPE)
    private String diseaseType;

    @Column(name = FieldConstants.VALUE)
    private String value;

}

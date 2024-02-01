package com.mdtlabs.coreplatform.adminservice.model.entity;


import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * <p>
 * This class is an Entity represent Classification fields.
 * </p>
 *
 * @author Karthick M created on Jun 30, 2024
 *
 */
@Data
@Entity
@Table(name = FieldConstants.TABLE_CLASSIFICATION)
public class Classification extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.DISPLAY_ORDER)
    private int displayOrder;

    public Classification() {
    }

    public Classification(String name) {
        this.name = name;
    }
}

package com.mdtlabs.coreplatform.adminservice.model.entity;


import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import com.mdtlabs.coreplatform.adminservice.constants.TableConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * <p>
 * This class is an Entity represent DosageForm fields.
 * </p>
 *
 * @author Jayarathinam created on Feb 20, 2024
 */
@Data
@Entity
@Table(name = TableConstants.TABLE_MEDICATION_GROUP)
public class MedicationGroup extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.DISPLAY_ORDER)
    private int displayOrder;

    public MedicationGroup() {
    }

    public MedicationGroup(String name) {
        this.name = name;
    }

}


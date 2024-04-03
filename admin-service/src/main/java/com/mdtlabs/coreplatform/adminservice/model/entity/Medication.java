package com.mdtlabs.coreplatform.adminservice.model.entity;

import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import com.mdtlabs.coreplatform.adminservice.constants.TableConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.TenantBaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * <p>
 * This class is an Entity represent Medication fields.
 * </p>
 *
 * @author Karthick M created on Jun 30, 2024
 *
 */
@Data
@Entity
@Table(name = TableConstants.TABLE_MEDICATION)
public class Medication extends BaseEntity {

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.CLASSIFICATION_NAME)
	private String classificationName;

	@Column(name = FieldConstants.BRAND_NAME)
	private String brandName;

	@Column(name = FieldConstants.DOSAGE_FORM_NAME)
	private String dosageFormName;

	@Column(name = FieldConstants.CLASSIFICATION_ID)
	private Long classificationId;

	@Column(name = FieldConstants.DOSAGE_FORM_ID)
	private Long dosageFormId;

	@Column(name = FieldConstants.BRAND_ID)
	private Long brandId;

    @Column(name = FieldConstants.COUNTRY_ID)
	private Long countryId;
   
}

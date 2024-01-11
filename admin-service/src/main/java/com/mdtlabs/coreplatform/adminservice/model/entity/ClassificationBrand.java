// package com.mdtlabs.coreplatform.adminservice.model.entity;


// import lombok.Data;

// import javax.persistence.Column;
// import javax.persistence.Entity;
// import javax.persistence.JoinColumn;
// import javax.persistence.ManyToOne;
// import javax.persistence.Table;

// /**
//  * This class represent the ClassificationBrand Entity.
//  * 
//  * @author Niraimathi S
//  *
//  */
// @Entity
// @Table(name = TableConstants.TABLE_CLASSIFICATION_BRAND)
// @Data
// public class ClassificationBrand extends TenantBaseEntity {

// 	private static final long serialVersionUID = 1L;

// 	@Column(name = FieldConstants.COUNTRY_ID)
// 	private Long countryId;

// 	@JoinColumn(name = FieldConstants.BRAND_ID)
// 	@ManyToOne
// 	private Brand brand;

// 	@Column(name = FieldConstants.CLASSIFICATION_ID)
// 	private Long classificationId;

// 	public ClassificationBrand() {
// 	}

// 	public ClassificationBrand(Long countryId, Long classificationId, Brand brand) {
// 		this.countryId = countryId;
// 		this.classificationId = classificationId;
// 		this.setBrand(brand);
// 	}
// }

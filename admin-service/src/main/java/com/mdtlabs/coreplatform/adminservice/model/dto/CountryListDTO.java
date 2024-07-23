package com.mdtlabs.coreplatform.adminservice.model.dto;

import lombok.Data;

/**
 * This is an DTO class for Country entity.
 * 
 * @author Divya S
 *
 */
@Data
public class CountryListDTO {
	private long id;
	private String name;
	private int countyCount;
	private int subCountyCount;
	private int healthFacilityCount;
	private Long tenantId;
}

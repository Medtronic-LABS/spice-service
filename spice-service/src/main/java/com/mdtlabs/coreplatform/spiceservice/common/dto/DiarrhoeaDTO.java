package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;

@Data
public class DiarrhoeaDTO {
	
	private Integer id;
	private Boolean isDiarrhoea;
	private Boolean isBloodyDiarrhoea;
	private List<String> sings = new ArrayList<>();
	private String zincDispensedStatus;
	private String orsDispensedStatus;
	private Long numberOfDaysDiarrhoea;

}

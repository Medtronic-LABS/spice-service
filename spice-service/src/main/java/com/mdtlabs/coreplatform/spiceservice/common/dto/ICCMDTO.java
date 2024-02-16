package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class ICCMDTO {

	private Boolean isUnusualSleepy;
	private Boolean isConvulsionPastFewDays;
	private Boolean isVomiting;
	private Boolean isBreastfeed;
	private String MUACCode;
	private boolean hasOedemaOfBothFeet;
	private boolean hasCough;
	private boolean hasFever;
	private boolean hasDiarrhoea;
	private DiarrhoeaDTO diarrhoea;

}

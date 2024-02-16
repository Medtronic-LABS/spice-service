package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class TbDTO {
	
    private Long id;
    private Long householdNo;
    private Long patientId;
    private String name;
    private Long villageId;
    private boolean isHasCough;
    private boolean isCoughLastedThan2Weeks;
    private boolean isDrenchingSweats;
    private boolean isHasFever;
    private boolean isWeightLoss;
    private String houseHoldUUID;
}

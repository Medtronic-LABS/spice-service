package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class HouseholdMemberLinkDTO {

    private String memberId;

    private String patientId;

    private String name;

    private String villageId;

    private String status;

    private Boolean isShow;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.util.List;

@Data
public class CBSNotificationDTO {

    private String memberName;
    private String memberPhoneNumber;
    private String villageName;
    private String chwName;
    private String chwPhoneNumber;
    private String countryCode;
    private List<String> notifiableConditions;
}

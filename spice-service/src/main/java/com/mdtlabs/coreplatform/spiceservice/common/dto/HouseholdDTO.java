package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

@Data
public class HouseholdDTO {

    private String id;
    private Long householdNo;
    private String name;
    private Long villageId;
    private String landmark;
    private String headPhoneNumber;
    private int noOfPeople;
    private boolean ownedHandWashingFacilityWithSoap;
    private boolean ownedTreatedBedNet;
    private Boolean ownedAnImprovedLatrine;
    private Integer bedNetCount;
    private List<HouseholdMemberDTO> householdMembers;
    private String houseHoldUUID;
}
package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMember;

import lombok.Data;

@Data
public class HouseholdDTO {

    private Long id;
    private String name;
    private Long villageId;
    private String landmark;
    private String headPhoneNumber;
    private Integer noOfPeople;
    private Long householdNo;
    private boolean ownedHandWashingFacilityWithSoap;
    private boolean ownedTreatedBedNet;
    private Boolean ownedAnImprovedLatrine;
    private Integer bedNetCount;
    private List<HouseholdMemberDTO> householdMembers;
    private boolean isValidHousehold = true;

}
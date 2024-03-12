package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Household entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class HouseholdDTO {

    private String id;

    private String referenceId;

    private Long householdNo;

    private String name;

    private String village;

    private String landmark;

    private String headPhoneNumber;

    private int noOfPeople;

    private boolean ownedHandWashingFacilityWithSoap;

    private boolean ownedTreatedBedNet;

    private Boolean ownedAnImprovedLatrine;

    private Integer bedNetCount;

    private List<HouseholdMemberDTO> householdMembers;

    private String houseHoldUUID;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

}
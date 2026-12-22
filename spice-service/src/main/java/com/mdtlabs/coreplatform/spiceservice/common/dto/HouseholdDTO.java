package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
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

    private String baseEntityId;

    private String householdNo;

    private Integer disabilityPersonsCount;

    private String householdHeadOccupation;

    private String otherOccupation;

    private String name;

    private String village;

    private String villageId;

    private int noOfPeople;

    private List<HouseholdMemberDTO> householdMembers;

    private String version;

    private Date lastUpdated;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    //to add
    private String subVillageId;

    //to add
    private String subVillage;

    //to add
    private String householdType;

    //to add
    private Double monthlyIncome;

    //to add
    private String monthlyIncomeRange;

    //to add
    private Long shasthyaShebikaId;

    private Long createdAt;

    private Long updatedAt;

    /**
     * UHIS-3826 (WB1-B8, PRD UC-07): the registration form and version this record was captured on; optional (null
     * from older apps). Checked against the published versions before it is stored.
     */
    private List<FormVersionRefDTO> formVersions;

}
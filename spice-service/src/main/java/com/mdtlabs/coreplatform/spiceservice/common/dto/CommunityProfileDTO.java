package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;
import lombok.Data;

/**
 * <p>
 * This is a DTO class for community profile information.
 * </p>
 *
 * @author John Kennedy A Created on Feb 19, 2025.
 */
@Data
public class CommunityProfileDTO {

    private String id;

    private ProvenanceDTO provenance;

    private String description;

    private Date communityRegisteredDate;

    private String villageId;

    private WaterAndSanitation waterAndSanitationFacilities;

    private Infrastructure infrastructure;

    private EmergencyManagementPlan emergencyManagementPlan;

    private Double latitude;

    private Double longitude;

    @Data
    public static class WaterAndSanitation{
        private String numberOfImprovedWaterSources;
        private String numberOfNonImprovedWaterSources;
        private String numberOfImprovedToilets;
        private String numberOfNonImprovedToilets;
        private String numberOfHandPumpsNotFunctional;
    }

    @Data
    public static class Infrastructure {
        private Boolean primarySchool;
        private Boolean juniorSecondarySchool;
        private Boolean seniorSecondarySchool;
        private Boolean market;
        private Boolean courtBarrie;
        private Boolean church;
        private Boolean mosque;
        private Boolean mobileNetworkCoverage;
        private List<String> selectedNetworks;
        private String otherNetwork;
        private List<String> marketDays;
        private Boolean chwHouseInCommunity;
        private String describeLocation;
    }

    @Data
    public static class EmergencyManagementPlan {
        private String nearestPHU;
        private String emergencyContactPHU;
        private Boolean accessRoadToPHU;
        private String emergencyTransportAvailable;
        private String nameOfEmergencyTransportContact;
        private String mobileNumberOfEmergencyTransportContact;
        private String nameOfAmbulanceDriver;
        private String mobileNumberOfAmbulanceDriver;
    }
}

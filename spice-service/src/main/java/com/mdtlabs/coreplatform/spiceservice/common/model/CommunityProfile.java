package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.vladmihalcea.hibernate.type.json.JsonBinaryType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.annotations.Type;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;

/**
 * <p>
 * This is a entity class for community profile.
 * </p>
 *
 * @author John Kennedy A Created on Feb 19, 2025.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = TableConstants.COMMUNITY_PROFILE)
public class CommunityProfile extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Column(name = FieldConstants.DESCRIPTION)
    private String description;

    @Column(name = FieldConstants.REGISTER_COMPLETED)
    private Date communityRegisteredDate;

    @Column(name = FieldConstants.VILLAGE_ID)
    private String villageId;

    @Column(name = FieldConstants.LATITUDE)
    private Double latitude;

    @Column(name = FieldConstants.LONGITUDE)
    private Double longitude;

    @Type(value = JsonBinaryType.class)
    @Column(name = FieldConstants.WATER_AND_SANITATION_FACILITIES, columnDefinition = "jsonb")
    private WaterAndSanitation waterAndSanitationFacilities;

    @Type(value = JsonBinaryType.class)
    @Column(name = FieldConstants.INFRASTRUCTURE, columnDefinition = "jsonb")
    private Infrastructure infrastructure;

    @Type(value = JsonBinaryType.class)
    @Column(name = FieldConstants.EMERGENCY_MANAGEMENT_PLAN, columnDefinition = "jsonb")
    private EmergencyManagementPlan emergencyManagementPlan;

    @Data
    public static class WaterAndSanitation implements Serializable {
        private String numberOfImprovedWaterSources;
        private String numberOfNonImprovedWaterSources;
        private String numberOfImprovedToilets;
        private String numberOfNonImprovedToilets;
        private String numberOfHandPumpsNotFunctional;
    }

    @Data
    public static class Infrastructure implements Serializable {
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
    public static class EmergencyManagementPlan implements Serializable {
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

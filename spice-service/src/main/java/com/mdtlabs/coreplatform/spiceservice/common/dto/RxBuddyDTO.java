package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for rx buddy information.
 * </p>
 *
 * @author John Kennedy A Created on Apr 04, 2025.
 */
@Data
public class RxBuddyDTO {

    private Long id;
    private String patientMemberId;
    private String patientId;
    private String villageId;
    private String householdId;
    private String type;
    private RegistryDTO registry;
    private List<FollowUpDTO> followUps;
    private Boolean isActive;

    @Data
    public static class RegistryDTO {
        private String relationShip;
        private String otherRelationship;
        private Long followUpId;
        private Boolean isMonitorSheetProvided;
        private String householdMemberId;
        private HouseholdMemberDTO householdMember;
        private RxBuddyDetailsDTO rxBuddyDetails;
        private Double latitude;
        private Double longitude;
        private ProvenanceDTO provenance;
        private Date nextVisitDate;
    }

    @Data
    public static class RxBuddyDetailsDTO {
        private String name;
        private String phoneNumber;
    }

    @Data
    public static class FollowUpDTO {
        private Long id;
        private Long followUpId;
        private List<Date> monitoringSheet;
        private Boolean isSymptomsGettingWorse;
        private Boolean hadReactionToYourMedications;
        private Double latitude;
        private Double longitude;
        private ProvenanceDTO provenance;
        private Date nextVisitDate;
    }
}

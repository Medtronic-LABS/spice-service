package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Householdmember entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class HouseholdMemberDTO {

    private String id;

    private String referenceId;

    private String baseEntityId;

    private String name;

    private String householdId;

    private String phoneNumber;

    private String phoneNumberCategory;

    private String patientId;

    private String patientReference;

    private String gender;

    private String initial;

    private String signature;

    private String village;

    private String villageId;

    private String otherVillage;

    private String householdHeadRelationship;

    private Date dateOfBirth;

    private String version;

    private Date lastUpdated;

    private ProvenanceDTO provenance;

    private Boolean isChild;

    private String motherPatientId;

    private Boolean isPregnant;

    private Boolean isActive;

    private String memberId;

    private Boolean assignHousehold;

    private List<HouseholdMemberDTO> children;

    private String deceasedReason;

    private Double latitude;

    private Double longitude;

    private Boolean hasTbContactTracing;

    private String motherMemberId;


    /** Identity document type (e.g. national-id). Stored in FHIR RelatedPerson identifier. */
    private String idType;

    /** National/identity document number. Stored in FHIR RelatedPerson identifier. */
    private String nationalId;

    /** Whether this member is the household head. Stored in FHIR RelatedPerson identifier. */
    private Boolean isHouseholdHead;

    /** Disability status: "present" or "absent". Stored in FHIR RelatedPerson extension. */
    private String disability;

    /** Marital status: "married", "single", or "unmarried". Stored in FHIR RelatedPerson extension. */
    private String maritalStatus;

    /** Guardian RelatedPerson FHIR id when synced, or full reference when resolved from guardianId in same bundle. */
    private String guardianFhirId;
    /** Local/offline guardian id when household not yet synced; resolved to guardianFhirId in batch sync. */
    private Long guardianId;

    /**
     * Guardian referenceId — the guardian member's baseEntityId/referenceId (a UUID). Used by
     * data migration to link a child to its mother by UUID when {@code guardianId} (the numeric
     * in-app local id) is absent; resolved to guardianFhirId in batch sync.
     */
    private String guardianReferenceId;

    private Long createdAt;

    private Long updatedAt;

    private Long subVillageId;

    private String subVillage;

    private String householdReferenceId;

    private Long shasthyaShebikaId;

    /**
     * Assessments linked to this member for offline sync (e.g. PNC mother with pncIllness / highRiskMother / gapsInPnc).
     */
    private List<AssessmentDTO> assessments;

    private Long shasthyaKormiId;

    /** Spice user id who created this member; set from request context before FHIR persist. */
    private Long createdBySpiceUserId;

    /** Role name at member creation; set from request context before FHIR persist. */
    private String createdByRoleName;

    private String qrCode;

    /**
     * UHIS-3826 (WB1-B8, PRD UC-07): the registration form and version this record was captured on; optional (null
     * from older apps). Checked against the published versions before it is stored.
     */
    private List<FormVersionRefDTO> formVersions;
}

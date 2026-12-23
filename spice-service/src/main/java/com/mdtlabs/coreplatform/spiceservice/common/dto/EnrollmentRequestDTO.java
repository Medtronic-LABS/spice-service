package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * EnrollmentRequestDTO to handle request for Enrollment.
 *
 * @author Karthick M created on Aug 05, 2024
 */
@Data
public class EnrollmentRequestDTO {

    private BioDataDTO bioData;

    private BioMetricsDTO bioMetrics;

    private Long healthFacilityId;

    private String healthFacilityFhirId;

    private String initial;

    private Long tenantId;

    private Map<String, Object> qrCard;

    private String qrCode;

    private String bmiCategory;

    /**
     * RelatedPerson fhirId. When set, {@code registerPatientAndMember} enrolls
     * this existing member instead of creating a new one.
     */
    private String memberId;

    private Long virtualId;

    private ProvenanceDTO provenance;

    private String patientReference;

    private String memberReference;

    /**
     * RelatedPerson fhirId of an existing member to enroll. Same meaning as
     * {@code memberId} for inbound calls; that field is also written during register.
     */
    private String id;

    /** Patient fhirId. Not the enroll key used by {@code registerPatientAndMember}. */
    private String patientId;

    /** Stable offline/mobile entity id; stored on RelatedPerson as base-entity-id. */
    private String baseEntityId;

    private List<Map<String, Object>> customizedWorkflows;

    private NcdPatientStatus patientDiagnosisStatus;

    private PatientHealthHistoryDTO patientHealthHistory;

    private HealthFacility healthFacility;

    private Boolean isDuplicateNudge;

    /**
     * UHIS-3826 (WB1-B8, PRD UC-07): the enrollment form and version this record was captured on; optional (null from
     * older apps). Checked against the published versions before it is stored.
     */
    private List<FormVersionRefDTO> formVersions;
}

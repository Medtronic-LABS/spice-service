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

    private String memberId;

    private Long virtualId;

    private ProvenanceDTO provenance;

    private String patientReference;

    private String memberReference;

    private String id;

    private String patientId;

    /** Stable offline/mobile entity id; stored on RelatedPerson as base-entity-id. */
    private String baseEntityId;

    private List<Map<String, Object>> customizedWorkflows;

    private NcdPatientStatus patientDiagnosisStatus;

    private PatientHealthHistoryDTO patientHealthHistory;

    private HealthFacility healthFacility;

    private Boolean isDuplicateNudge;
}

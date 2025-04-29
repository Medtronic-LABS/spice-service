package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * This DTO class is used for patient status
 *
 * @author Praveem created on Apr 22, 2025
 */
@Data
public class PatientStatusRequestDTO {

    private String patientId;

    private String memberId;

    private String patientStatus;

    private String encounterType;

    private String encounterName;

    private String type;

    private String referredReason;

    private ProvenanceDTO provenance;
}

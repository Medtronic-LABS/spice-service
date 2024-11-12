package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class PatientValidationResponseDTO {

    private boolean showAlert;

    private String message;

    private BioDataDTO patientDetails = null;

    private String patientStatus;

    private String programId;

    private String siteName;

    private String districtId;

    private String chiefdomId;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * NCD, eye-care, and cataract counts displayed on the PO and FO dashboards. PO and FO share this one
 * response contract; it must stay identical to fhir-mapper's {@code PractitionerDashboardCountDTO}.
 */
@Data
public class PractitionerDashboardCountDTO {

    private long ncdScreening;
    private long ncdReferred;
    private long ncdFollowUpAssessment;
    private long totalNcdServices;
    private long linkedToCare;
    private long totalEyeScreening;
    private long glassesSold;
    private long cataractScreening;
    private long ncdServicesInCataractCamp;
    private long patientsReferredForOperation;
}

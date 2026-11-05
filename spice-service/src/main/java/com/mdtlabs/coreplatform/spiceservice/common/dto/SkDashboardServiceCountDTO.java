package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * DTO returning every metric shown on the SK App Dashboard for a user within a date range,
 * optionally scoped to a single SS (Shasthya Shebika). Mirror of fhir-mapper's
 * {@code SkDashboardServiceCountDTO}, passed through as-is by spice-service.
 * </p>
 */
@Data
public class SkDashboardServiceCountDTO {

    private String userId;

    private Long ssId;

    private String startDate;

    private String endDate;

    private long pregnancyRegistration;

    private long ancServices;

    private long pwRegisteredWithIn3AndReceivedAnc;

    private long threeOrMoreAncServices;

    private long pregnancyOutcome;

    private long pncWithin72Hours;

    private long pncAfter72Hours;

    private long highriskPregnantWomen;

    private long under2childrenCounselled;

    private long houseHoldsRegistered;

    private long familyPlanningCounselled;

    private long ncdScreening;

    private long ncdReferred;

    private long ncdFollowUpAssessment;

    private long totalNcdServices;

    private long linkedToCare;

    private long eyeCareCount;

    private long cataractCount;

    private long glassesSold;

    private long otherServices;

    private long ncdServicesInCataractCampCount;

    private long patientsReferredForOperationCount;
}

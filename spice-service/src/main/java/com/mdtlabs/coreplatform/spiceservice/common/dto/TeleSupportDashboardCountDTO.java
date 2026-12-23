package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * The Tele Support dashboard counts returned by cfr-service {@code POST /tele-support/dashboard-count}
 * (UHIS-3838). cfr-service calculates them from the report database for the authenticated user.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class TeleSupportDashboardCountDTO {

    private long totalCalls;

    private long successfulCalls;

    private long unsuccessfulCalls;

    private long agreedToVisitUhc;

    private long notAgreedToVisitUhc;

    private long currentTeleL2c;

    private long totalTeleL2c;

    /** Average duration of a successful call as {@code mm:ss}, e.g. {@code 03:24}. */
    private String averageCallDuration;

    /** Successful calls per day with at least one call, two decimals. */
    private BigDecimal averageCallsPerDay;
}

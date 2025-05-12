package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.io.Serializable;
import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Opportunistic Infections.
 * </p>
 *
 * @author Jayarathinam Created on May 10, 2025.
 */
@Data
public class OpportunisticInfectionsDTO {

    private DatePeriod tbPreventiveDateRange;

    private DatePeriod cotrimoxazoleDateRange;

    private DatePeriod tbTreatmentDateRange;

    private DatePeriod cryptococcalMeningitisDateRange;

    @Data
    public static class DatePeriod implements Serializable {
        private Date startDate;
        private Date endDate;
    }
}

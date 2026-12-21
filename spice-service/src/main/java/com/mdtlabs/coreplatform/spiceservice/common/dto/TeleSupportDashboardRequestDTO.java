package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for cfr-service {@code POST /tele-support/dashboard-count} (UHIS-3838): the period as inclusive
 * Bangladesh calendar days in {@code yyyy-MM-dd}. There is no user id: cfr-service always uses the
 * authenticated user.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeleSupportDashboardRequestDTO {

    private String startDate;

    private String endDate;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for cfr-service {@code POST /tele-support/dashboard-count} (UHIS-3838): the period as inclusive
 * Bangladesh calendar days in {@code yyyy-MM-dd}. There is no user id: cfr-service always uses the
 * authenticated user.
 * <p>
 * {@link #upazilaIds} is set only for HE and the TeleCounsellor roles, {@link #followUpType} also for NURSE. Both
 * are left out of the JSON when unset, so the body sent for every other role is unchanged.
 * </p>
 */
@Data
@NoArgsConstructor
public class TeleSupportDashboardRequestDTO {

    private String startDate;

    private String endDate;

    /** Upazila (chiefdom) ids as the app sent them; cfr-service drops nulls and duplicates. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<Long> upazilaIds;

    /** Follow-up type as the app sent it; cfr-service validates it. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String followUpType;

    public TeleSupportDashboardRequestDTO(String startDate, String endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
    }
}

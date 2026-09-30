package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for request patient count details.
 * </p>
 *
 * @author shrikanth Created on September 17, 2024.
 */
@Data
public class DashboardDetailsRequestDTO {
    private String userId;

    private String sortField;

    private Map<String, OffsetDateTime> customDate;

    /**
     * Optional SS (Shasthya Shebika) id to scope the SK dashboard counts to a single SS.
     * When null, counts are aggregated across every SS assigned to {@link #userId}.
     */
    private Long ssId;
}

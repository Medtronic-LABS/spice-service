package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * Call history entry for the Tele Support patient record screen.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TeleSupportCallInfoDTO {

    private Date callDate;

    private String calledBy;

    private String calledByRole;

    private String callCategory;

    private String callStatus;

    private Boolean agreedToVisit;

    private String reason;

    private Double callDuration;
}

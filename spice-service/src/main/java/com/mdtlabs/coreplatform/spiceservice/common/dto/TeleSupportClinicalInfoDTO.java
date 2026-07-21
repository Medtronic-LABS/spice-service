package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * Clinical visit entry for the Tele Support patient record screen.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TeleSupportClinicalInfoDTO {

    private Date visitDate;

    private String visitPlace;

    private String performedBy;

    private String performedByRole;

    private String bloodPressure;

    private String bgFbs;

    private List<String> symptoms;

    private List<String> medications;

    private Boolean referredToCc;
}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * Aggregated Tele Support patient record response.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TeleSupportPatientRecordDTO {

    private TeleSupportBioDataDTO bioData;

    private List<TeleSupportClinicalInfoDTO> lastTenClinicalInformation;

    private List<TeleSupportCallInfoDTO> lastTenCallInformation;
}

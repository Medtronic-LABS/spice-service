package com.mdtlabs.coreplatform.spiceservice.common.dto.pregnancy;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * This DTO class for Pregnancy Anc details.
 *
 * @author Gokul A created on Aug 14, 2024
 */
@Data
public class PregnancyAncDTO {
    private List<PregnancySymptomDTO> pregnancySymptoms;
    private String gestationalPeriod;
    private Boolean attendedAncClinic;
    private String pregnancyOtherSymptoms;
    private Boolean isIronFolateProvided;
    private Boolean isInterestedToEnroll;
    private Boolean isMosquitoNetProvided;
    private String lastMenstrualPeriodDate;
    private Boolean isIptDrugProvided;
    private Boolean isPregnant;
}

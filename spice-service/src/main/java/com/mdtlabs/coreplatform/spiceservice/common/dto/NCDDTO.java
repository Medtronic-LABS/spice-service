package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Map;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for NCD and signsAndSymptoms.
 * </p>
 *
 * @Author Arathi Prabakaran Created on March 11, 2025.
 */
@Data
public class NCDDTO {

    private NCDDetails ncdDetails;
    
    private SignsAndSymptomsDTO signsAndSymptoms;
    
    private String bmiCategory;
    
    private BpLogDTO bpLog;
    
    private GlucoseLogDTO glucoseLog;
    
    private SymptomsLogDTO symptomsLog;

    private String cvdRiskLevel;

    private Integer cvdRiskScore;

    private Map<String, Object> generalInformation;

    private String referralFacilityType;

    private BiometricDTO biometric;

    private EyeCareDTO eyeCare;
}
  

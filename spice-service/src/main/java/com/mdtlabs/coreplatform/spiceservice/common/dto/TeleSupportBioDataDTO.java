package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * Bio data card for the Tele Support patient record screen.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TeleSupportBioDataDTO {

    private String firstName;

    private String lastName;

    private String gender;

    private String mobileNumber;

    private Double height;

    private Double weight;

    private String upazilaName;

    private String unionName;

    private String villageName;

    private String address;

    private String diagnosis;

    private Date enrolledDate;

    private String cvdRisk;

    private Double bmi;

    private String comorbidity;

    private Date lastVisitDate;

    private Date nextVisitDate;

    private Date dateOfBirth;

    private Integer age;

    private String referredReason;

    private Date latestScreeningDate;

    private String latestScreenedByName;

    private String latestScreenedByRole;

    private Integer latestScreeningAvgSystolic;

    private Integer latestScreeningAvgDiastolic;

    private Integer latestScreeningAvgPulse;

    private String latestScreeningGlucoseType;

    private Double latestScreeningGlucoseValue;

    private String latestScreeningGlucoseUnit;
}

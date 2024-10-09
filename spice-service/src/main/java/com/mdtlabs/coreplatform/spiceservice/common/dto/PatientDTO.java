package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Patient Entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Apr 01, 2024.
 */
@Data
public class PatientDTO {
    private String requestFrom;

    private String id;

    private String name;

    private Date birthDate;

    private String patientId;

    private String gender;

    private String village;

    private String phoneNumber;

    private Long age;

    private String Performer;

    private String memberId;

    private String fhirUrl;

    private String chw;

    private String HHId;

    private Boolean isPregnant;

    private String type;

    private List<String> diagnosisType;
}

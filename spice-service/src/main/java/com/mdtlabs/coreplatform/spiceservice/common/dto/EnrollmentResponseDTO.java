package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * This is DTO  class for response for enrollment.
 * 
 * @author Karthick M created on Aug 05, 2024
 */
@Data
public class EnrollmentResponseDTO {
    
    private Date dateOfEnrollment;

    private String name;

    private String gender;

    private Integer age;

    private String programId;

    private String nationalId;

    private String phoneNumber;

    private String facilityName;
}

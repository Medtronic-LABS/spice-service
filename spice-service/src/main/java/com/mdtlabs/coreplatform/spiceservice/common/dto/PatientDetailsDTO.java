package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Patient Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Apr 01, 2024.
 */
@Data
public class PatientDetailsDTO {

    private String id;

    private String name;

    private Date birthDate;

    private String patientId;

    private String gender;

    private String village;

    private String villageId;

    private String landmark;

    private String phoneNumber;

    private String memberId;

    private String chwName;

    private String childPatientId;

    private String chwPhoneNumber;

    private String houseHoldId;

    private String relationship;

    private Long houseHoldNumber;

    private Boolean isPregnant;

    private PregnancyDetailsDTO pregnancyDetails;

    private String phoneNumberCategory;

    private String pregnancyStatus;

    private List<DiagnosisDTO.DiseaseDTO> diagnosis;

    private Boolean isActive;

}

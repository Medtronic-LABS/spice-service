package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

@Data
public class PatientDTO {
	
	private String id;
    private String name;
    private Date birthDate;
    private String patientId;
    private String gender;
    private String village;
    private Long age;
    private String Performer;
    private String memberId;
    private String fhirUrl;

}

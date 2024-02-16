package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

@Data
public class AssessmentDTO {

	private String id;
	private boolean isIccmAssessment;
	private String householdId;
	private String assessmentType;
	private ICCMDTO iccm;
	private PatientDTO patient;
	private Date startTime;
	private Date endTime;
	private String tenantId;
	private boolean referred;
	private TbDTO tb;

}

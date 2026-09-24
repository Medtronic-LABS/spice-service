package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * This class is a Data Transfer object for NCD medical review request.
 * 
 * @author Karthick M
 *
 */
@Data
public class NCDMedicalReviewDTO  {

	private InitialMedicalReviewDTO initialMedicalReview;

	private ContinuousMedicalReviewDTO continuousMedicalReview;

	private Boolean isPregnant;

	private String qrCode;
	
	private Date nextMedicalReviewDate;

	private String patientReference;

	private String encounterReference;

	private String patientStatus;

	private String compliance;

	private Boolean hasSymptoms;

	private ProvenanceDTO provenance;

	private String memberReference;

	private String villageId;

	private String shasthyaShebikaId;

	/**
	 * Optional CVD risk level (e.g. "Low risk"). Stored as a vital Observation
	 * on the ncdmedicalreview Encounter, not on the BP log.
	 */
	private String cvdRiskLevel;

	/**
	 * Optional CVD risk score percentage. Stored as a vital Observation
	 * on the ncdmedicalreview Encounter, not on the BP log.
	 */
	private Integer cvdRiskScore;

	/**
	 * Optional CVD risk display string (e.g. "6% - Low risk").
	 */
	private String cvdRiskScoreDisplay;

}

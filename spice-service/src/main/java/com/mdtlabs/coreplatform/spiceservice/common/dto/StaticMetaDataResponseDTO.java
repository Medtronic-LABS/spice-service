package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.PatientStatus;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for static meta data of above and under 5Y response.
 * </p>
 *
 * @author Jeyaharini Ananthakrishnan Created on Mar 13, 2024.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StaticMetaDataResponseDTO {
	
	private List<MedicalSuppliesDTO> medicalSupplies;
	
	private List<PatientStatus> patientStatus;
	
	private List<SystemicExaminationDTO> systemicExaminations;
	
	private List<PresentingComplaintsDTO> presentingComplaints;
	
	private List<DiseaseCategoryDTO> diseaseCategories;
	
	private List<CounselledOnDTO> counselledOn;
	
	private List<Examination> examinations;

	private List<Symptom> symptoms;

	private List<ObstetricExaminationDTO> obstetricExaminations;
	
	private List<PregnancyHistoryDTO> pregnancyHistories;

}

package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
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
	
	private List<MetaDataDTO> medicalSupplies;
	
	private List<MetaDataDTO> patientStatus;
	
	private List<SystemicExaminationDTO> systemicExaminations;
	
	private List<PresentingComplaintsDTO> presentingComplaints;
	
	private List<DiseaseCategoryDTO> diseaseCategories;
	
	private List<MetaDataDTO> counselledOn;
	
	private List<Examination> examinations;

	private List<Symptom> symptoms;

	private List<ObstetricExaminationDTO> obstetricExaminations;
	
	private List<MetaDataDTO> pregnancyHistories;

	private List<MetaDataDTO> cost;

	private List<MetaDataDTO> bloodGroup;

}

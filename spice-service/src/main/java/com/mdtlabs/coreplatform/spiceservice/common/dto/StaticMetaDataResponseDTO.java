package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.model.PatientStatus;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for static meta data of above and under 5Y response.
 * </p>
 *
 * @author Jeyaharini Ananthakrishnan Created on Mar 13, 2024.
 */
@Data
public class StaticMetaDataResponseDTO {
	
	private List<MedicalSuppliesDTO> medicalSupplies;
	
	private List<PatientStatus> patientStatus;
	
	private Map<String, List<SystemicExaminationDTO>> systemicExaminations;
	
	private List<PresentingCompliaintsDTO> presentingComplaints;
	
	private Map<Long, DiseaseCategoryDTO> diseaseCategories;
	
	private List<CounselledOnDTO> counselledOn;
	
	private Map<String, List<Map<Long, ExaminationDTO>>> examinations;

}

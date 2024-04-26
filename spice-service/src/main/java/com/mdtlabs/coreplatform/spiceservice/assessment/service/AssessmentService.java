package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;

/**
 * <p>
 * This class is a service class to perform operation on Assessment
 * operations.
 * </p>
 *
 * @author Jeyaharini T A created on Feb 10, 2024
 */
public interface AssessmentService {

	/**
	 * <p>
	 * To create TB workflow
	 * </p>
	 *
	 * @param assessmentDTO Assessment Details
	 * @return AssessmentDTO
	 */
	AssessmentDTO createAssessment(AssessmentDTO assessmentDTO);

	/**
	 * Get follow up Patient from assessmentDTO
	 *
	 * @param type - Enum Appointment type
	 * @param assessmentDTO  -assessmentDTO String
	 * @param patientAssessmentDTO -assessmentDTO
	 */
	void createFollowUpDetails(AssessmentDTO assessmentDTO, AppointmentType type, AssessmentDTO patientAssessmentDTO);
}

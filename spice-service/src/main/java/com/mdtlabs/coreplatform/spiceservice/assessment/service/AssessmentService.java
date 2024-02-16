package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;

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
	 * @param assessmentDto
	 * @return AssessmentDTO
	 */
	AssessmentDTO createTB(AssessmentDTO assessmentDTO);
}

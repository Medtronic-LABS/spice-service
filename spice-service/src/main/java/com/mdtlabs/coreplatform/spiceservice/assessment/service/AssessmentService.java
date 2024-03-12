package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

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
	 * Get Patient Referral Ticket by PatientId
	 * @param requestDTO patient Id
	 * @return List of Tickets
	 */
	List<ReferralTicketDTO> getReferralTickets(RequestDTO requestDTO);
}

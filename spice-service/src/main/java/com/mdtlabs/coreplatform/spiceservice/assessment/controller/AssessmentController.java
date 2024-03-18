package com.mdtlabs.coreplatform.spiceservice.assessment.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * <p>
 * This class is a controller class to perform operation on Assessment.
 * </p>
 *
 * @author Jeyaharini T A created on Feb 10, 2024
 */
@RestController
@RequestMapping(value = "/assessment")
@Validated
public class AssessmentController {
	
	@Autowired
	AssessmentService assessmentService;
	
	/**
	 * <p>
	 * Create Assessment for patient.
	 * </p>
	 *
	 * @param assessmentDTO Assessment Details
	 * @return SuccessResponse
	 */
    @PostMapping("/create")
    public SuccessResponse<AssessmentDTO> createAssessment(@RequestBody AssessmentDTO assessmentDTO) {
        return new SuccessResponse<>(SuccessCode.ASSESSMENT_SAVE, assessmentService.createAssessment(assessmentDTO), HttpStatus.OK);
    }

	/**
	 * Get Patient Referral Ticket by PatientId
	 * @param requestDTO patient Id
	 * @return List of Tickets
	 */
	@PostMapping("/referral-tickets")
	public SuccessResponse<ReferralTicketDTO> getReferralTicket(@RequestBody RequestDTO requestDTO) {
		List<ReferralTicketDTO> referralTicketDTOS = assessmentService.getReferralTickets(requestDTO);
		if (referralTicketDTOS.isEmpty()) {
			throw new Validation(1001);
		}
		return new SuccessResponse<>(SuccessCode.GOT_PATIENT_TICKETS, referralTicketDTOS.getFirst(), HttpStatus.OK);
	}

}

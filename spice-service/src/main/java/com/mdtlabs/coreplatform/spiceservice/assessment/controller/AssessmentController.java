package com.mdtlabs.coreplatform.spiceservice.assessment.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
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
	 * To save TB workflow.
	 * </p>
	 *
	 * @param assessmentDTO
	 * @return SuccessResponse
	 */
    @PostMapping("/tb/create")
    public SuccessResponse<AssessmentDTO> createHousehold(@RequestBody AssessmentDTO assessmentDTO) {
        return new SuccessResponse<>(SuccessCode.ASSESSMENT_TB_SAVE, assessmentService.createTB(assessmentDTO), HttpStatus.OK);
    }

}

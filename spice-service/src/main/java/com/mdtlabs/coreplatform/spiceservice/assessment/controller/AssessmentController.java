package com.mdtlabs.coreplatform.spiceservice.assessment.controller;

import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;

/**
 * Controller for handling assessment-related operations.
 * <p>
 * This controller provides endpoints for creating and managing assessments within the application.
 * It leverages the {@link AssessmentService} to perform the business logic associated with each operation.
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
     * Endpoint for creating a new assessment.
     * <p>
     * This method accepts an {@link AssessmentDTO} object as input, representing the details of the assessment
     * to be created. It uses the {@link AssessmentService} to create the assessment and returns the created
     * assessment details as a {@link ResponseEntity}.
     * </p>
     *
     * @param assessmentDTO The assessment details to be created.
     * @return A {@link ResponseEntity} containing the created {@link AssessmentDTO}.
     */
    @PostMapping("/create")
    public ResponseEntity<AssessmentDTO> createAssessment(@RequestBody AssessmentDTO assessmentDTO) {
        return ResponseEntity.ok().body(assessmentService.createAssessment(assessmentDTO));
    }

	/**
	 * <p>
	 * This is a Java function that creates an assessment and returns a success response with the
	 * created assessment information.
	 * </p>
	 *
	 * @param assessmentDTO {@link AssessmentDTO} assessment dto is given
	 * @return {@link AssessmentDTO} AssessmentDto Entity is returned
	 */
	@PostMapping("/ncd/create")
	public ResponseEntity<AssessmentDTO> createNcdAssessment(@RequestBody AssessmentDTO assessmentDTO) {
        return ResponseEntity.ok().body(assessmentService.createNcdAssessment(assessmentDTO));
    }

}

package com.mdtlabs.coreplatform.spiceservice.patientpsychology.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.annotations.TenantValidation;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.PatientPsychologyService;

/**
 * This class is a controller class to perform operation on Patient Psychology entity.
 *
 * @author Jeyaharini T A Created on June 08 2023
 *
 */
@RestController
@RequestMapping(value = "/patient-psychology")
@Validated
public class PatientPsychologyController {

	@Autowired
	private PatientPsychologyService patientPsychologyService;
	
	/**
	 * <p>
	 * This method is used to add a new Patient Psychology.
	 * </p>
	 * 
	 * @param patientPsychologyRequestDTO
	 * @return PatientPsychology Entity.
	 */

	@PostMapping("/create")
	@TenantValidation
	public SuccessResponse<List<PatientPsychology>> addPatientPsychology(
			@RequestBody PatientPsychologyRequestDTO patientPsychologyRequestDTO) {
		return new SuccessResponse(SuccessCode.PATIENT_PSYCHOLOGY_SAVE,
				patientPsychologyService.addPatientPsychology(patientPsychologyRequestDTO),
				HttpStatus.CREATED);
	}

 }

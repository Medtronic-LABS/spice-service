package com.mdtlabs.coreplatform.spiceservice.patientpsychology.controller;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.annotations.TenantValidation;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyResponseDTO;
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
	
	private ModelMapper modelMapper = new ModelMapper();
		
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
		return new SuccessResponse<>(SuccessCode.PATIENT_PSYCHOLOGY_SAVE,
				patientPsychologyService.addPatientPsychology(patientPsychologyRequestDTO),
				HttpStatus.CREATED);
	}
	
    /**
     * <p>
     * This method is used to fetch Patient Psychology using patient tracker id
     * </p>
     * 
     * @param request
     * @return PatientPsychologyResponseDTO Entity
     */
	@PostMapping("/list")
	@TenantValidation
    public SuccessResponse<List<PatientPsychologyResponseDTO>> getPatientPsychologyList(@RequestBody PatientPsychologyRequestDTO request) {
        return new SuccessResponse<>(
                SuccessCode.PATIENT_PSYCHOLOGY_LIST,
                patientPsychologyService.getPatientPsychologyList(request),
                HttpStatus.OK
        );
    }


	/**
	 * <p>
	 * This method is used to update Patient Psychology.
	 * </p>
	 * 
	 * @param patientPsychologyRequestDTO
	 * @return PatientPsychology Entity.
	 */
	@PutMapping("/update")
	@TenantValidation
	public SuccessResponse<List<PatientPsychology>> updatePatientPsychology(
			@RequestBody PatientPsychologyRequestDTO patientPsychologyRequestDTO) {
		patientPsychologyService
				.updatePatientPsychology(patientPsychologyRequestDTO);
		return new SuccessResponse<>(SuccessCode.PATIENT_PSYCHOLOGY_UPDATE, HttpStatus.OK);
	}
	
	/**
	 * <p>
	 * Used to delete a Patient Psychology by its id.
	 * </p>
	 * 
	 * @param patientPsychology
	 * @return PatientPsychology entity
	 */
	@PostMapping("/remove")
	@TenantValidation
	public SuccessResponse<PatientPsychology> removePatientPsychology(
            @RequestBody PatientPsychologyRequestDTO patientPsychologyRequestDTO) {
		patientPsychologyService.removePatientPsychology(modelMapper.map(patientPsychologyRequestDTO, PatientPsychology.class));
        return new SuccessResponse<>(SuccessCode.PATIENT_PSYCHOLOGY_DELETE, HttpStatus.OK);
    }

}

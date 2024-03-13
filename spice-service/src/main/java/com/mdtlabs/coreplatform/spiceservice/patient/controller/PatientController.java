package com.mdtlabs.coreplatform.spiceservice.patient.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * <p>
 * This class is a controller class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 27, 2024
 */
@RestController
@RequestMapping(value = "/patient")
@Validated
public class PatientController {
    @Autowired
    private PatientService patientService;

    /**
     * Search patient
     *
     * @param patientRequestDTO - PatientRequest Entity
     * @return PatientRequest Entity
     */
    @PostMapping("/search")
    public SuccessResponse<PatientRequestDTO> searchPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return new SuccessResponse<>(SuccessCode.PATIENT_SEARCH, patientService.searchPatient(patientRequestDTO), HttpStatus.OK);
    }

    /**
     * Get patient list
     *
     * @param patientRequestDTO - PatientRequest Entity
     * @return PatientRequest Entity
     */
    @PostMapping("/list")
    public SuccessResponse<PatientRequestDTO> getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return new SuccessResponse<>(SuccessCode.PATIENT_SEARCH, patientService.getPatientList(patientRequestDTO), HttpStatus.OK);
    }
}

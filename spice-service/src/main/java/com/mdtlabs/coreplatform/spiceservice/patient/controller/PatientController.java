package com.mdtlabs.coreplatform.spiceservice.patient.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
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

import java.util.List;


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
     * Get patient list
     *
     * @param patientRequestDTO - PatientRequest Entity
     * @return PatientRequest Entity
     */

    @PostMapping("/list")
    public SuccessResponse<PatientDTO> getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        List<PatientDTO> patient = patientService.getPatientList(patientRequestDTO);
        return new SuccessResponse<>(SuccessCode.PATIENT_SEARCH, patient, HttpStatus.OK);
    }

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
     * Get a patientDTO form FHIR DB.
     *
     * @param patientDTO - patientDTO dto
     * @return patientDTO Entity
     */
    @PostMapping("/patientDetails")
    public SuccessResponse<PatientDTO> getPatientDetails(@RequestBody PatientDTO patientDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT, patientService.getPatientDetails(patientDTO), HttpStatus.OK);
    }
}

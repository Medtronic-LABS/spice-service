package com.mdtlabs.coreplatform.spiceservice.prescription.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;


/**
 * <p>
 * Controller class for managing medication request.
 * This controller is responsible for handling HTTP requests related to medication request.
 * </p>
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@RestController
@RequestMapping(value = "/prescription-request")
@Validated
public class PrescriptionController {

    @Autowired
    PrescriptionService prescriptionRequestService;
    /**
     * Endpoint for creating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param prescriptionRequestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/save")
    public SuccessResponse<FhirResponseDTO> createPrescriptionRequest(@RequestBody PrescriptionRequestDTO prescriptionRequestDTO) {
        prescriptionRequestService.createMedicationRequest(prescriptionRequestDTO);
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_STATUS, HttpStatus.OK);
    }

    /**
     * Endpoint for creating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/list")
    public SuccessResponse<PrescriptionRequestDTO> getPrescriptionRequest(@RequestBody RequestDTO requestDTO){
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_STATUS, prescriptionRequestService.getPrescriptionRequest(requestDTO) ,HttpStatus.OK);
    }
}

package com.mdtlabs.coreplatform.spiceservice.prescription.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

/**
 * Implementation of the PrescriptionRequestService implementation.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@Service
public class PrescriptionServiceImpl implements PrescriptionService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    /**
     * Endpoint for creating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public PrescriptionRequestDTO getPrescriptionRequest(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getPrescriptionRequest(CommonUtil.getAuthToken(), CommonUtil.getClient(),requestDTO);
    }

    /**
     * Updates prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionRequestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public void updateMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) {
        fhirServiceApiInterface.updatePrescriptionRequest(CommonUtil.getAuthToken(), CommonUtil.getClient(),prescriptionRequestDTO);
    }
}

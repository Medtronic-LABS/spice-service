package com.mdtlabs.coreplatform.spiceservice.prescription.service;

import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.spiceservice.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * Implementation of the MedicationRequestService interface.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
public interface PrescriptionService {

    /**
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionRequestDTO The prescription request DTO containing the data for adding medication-request reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    ResponseEntity<FhirResponseDTO> createMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO);

    /**
     * Gets prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return Prescription containing result of the operation.
     */
    PrescriptionRequestDTO getPrescriptionRequest(RequestDTO requestDTO);
}

package com.mdtlabs.coreplatform.spiceservice.prescription.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.spiceservice.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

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
    Map<String, String> createMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) throws IOException ;

    /**
     * Remove prescription by id
     *
     * @param prescriptionRequestDTO - PrescriptionRequestDTO
     */
    void removePrescription(PrescriptionRequestDTO prescriptionRequestDTO);

    /**
     * Gets list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return List of Prescription containing result of the operation.
     */
    List<PrescriptionDTO> getPrescriptions(RequestDTO requestDTO);

    /**
     * Gets prescription history by prescriptionId.
     * 
     * @param request
     * @return List<PrescriptionDTO> list of PrescriptionDTO
     */
    List<PrescriptionDTO> getPrescriptionHistory(RequestDTO request);

    /**
     * Get Patient's prescription data
     *
     * @param request
     * @return PrescriptionRequestDTO
     */
    PrescriptionHistoryDTO getPrescribedDetails(RequestDTO request);
}

package com.mdtlabs.coreplatform.spiceservice.prescription.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * Interface defining the contract for prescription-related services.
 * <p>
 * This interface outlines methods for managing prescriptions, including creating medication requests,
 * removing prescriptions, retrieving prescriptions, and accessing prescription history. It serves as a
 * bridge between the controller layer and the data access layer, facilitating operations on prescription data.
 * </p>
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
public interface PrescriptionService {

    /**
     * Retrieves a list of prescriptions based on a given criteria.
     * <p>
     * This method takes a {@link RequestDTO} containing criteria for filtering prescriptions and returns a list
     * of {@link PrescriptionDTO} objects that match these criteria. It is used to fetch prescriptions based on
     * specific requirements.
     * </p>
     *
     * @param requestDTO The DTO containing the criteria for filtering prescriptions.
     * @return A list of {@link PrescriptionDTO} objects matching the criteria.
     */
    List<PrescriptionDTO> getPrescriptions(RequestDTO requestDTO);

    /**
     * Retrieves detailed prescription information for a patient.
     * <p>
     * This method takes a {@link RequestDTO} and returns a {@link PrescriptionHistoryDTO} containing detailed
     * information about a patient's prescriptions. It is used to access comprehensive prescription details,
     * including medication names, dosages, and administration instructions.
     * </p>
     *
     * @param request The DTO containing criteria for retrieving prescription details.
     * @return A {@link PrescriptionHistoryDTO} containing detailed prescription information.
     */
    PrescriptionHistoryDTO getPrescribedDetails(RequestDTO request);

    /**
     * Retrieves the fill prescription details for a given request.
     * <p>
     * This method accepts a {@link RequestDTO} containing the he patient ID and returns a list of
     * {@link PrescriptionDTO} objects representing the fill prescription's.
     * </p>
     *
     * @param request The DTO containing the patient ID for who fill prescription is requested.
     * @return A list of {@link PrescriptionDTO} objects representing the fill prescription's.
     */
    List<PrescriptionDTO> getFillPrescriptions(RequestDTO request);

    /**
     * Updates a medication request dispense details based on given details.
     * <p>
     * This method takes a {@link PrescriptionRequestDTO} containing prescription dispense
     * details to update medication request dispense details
     * </p>
     *
     * @param prescriptionRequestDTO The prescription request DTO containing the data for
     *                               update medication-request dispense details.
     * @return A map containing the response data indicating the result of the operation.
     */
    Map<String, String> updateFillPrescription(PrescriptionRequestDTO prescriptionRequestDTO);

    /**
     * Retrieves the fill prescription history for a given patient visit id.
     * <p>
     * This method accepts a {@link RequestDTO} containing the patient visit id and returns a list of
     * {@link PrescriptionDTO} objects representing the fill prescription's history. It is useful for tracking
     * changes or reviewing the fill prescription history of a patient.
     * </p>
     *
     * @param request The DTO containing the patient visit id for which history is requested.
     * @return A list of {@link PrescriptionDTO} objects representing the fill prescription's history.
     */
    List<PrescriptionDTO> getRefillPrescriptionHistory(RequestDTO request);
}

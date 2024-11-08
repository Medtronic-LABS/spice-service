package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WgsDataDTO;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
public interface PatientService {

    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO);

    /**
     * To get patient details
     *
     * @param patientDTO A PatientDTO objects.
     * @return The method is returning a PatientDTO object.
     */
    PatientDetailsDTO getPatientDetails(PatientDTO patientDTO);

    /**
     * To get patient list
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO);

    /**
     * Get Patient status by PatientId
     *
     * @param requestDTO patient Id
     * @return Status
     */
    Map<String, Object> getPatientStatus(RequestDTO requestDTO);

    /**
     * Update Patient Status by PatientId
     *
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    Boolean updateStatusOfServiceRequest(RequestDTO requestDTO);

    /**
     * Get Patient Referral Ticket by PatientId
     *
     * @param requestDTO patient Id
     * @return List of Tickets
     */
    List<ReferralTicketDTO> getReferralTickets(RequestDTO requestDTO);


    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO);

    /**
     * Creates a Patient resource in a FHIR Bundle by using patient id.
     *
     * @param request The RequestDTO object containing the Patient data.
     * @return The ID of the created Patient resource.
     */
    String createPatientByPatientId(RequestDTO request);

    /**
     * Creates patient diagnosis.
     *
     * @param diagnosis
     */
    void createDiagnosis(DiagnosisDTO diagnosis);

    /**
     * Gets a patient diagnosis.
     *
     * @param request
     * @return
     */
    List<DiseaseDTO> getPatientDiagnosis(RequestDTO request);

    /**
     * Get patient pregnancy information by villages
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request);

    /**
     * <p>
     *     Retrieves the calculated growth standards data for a patient based on the provided WgsDataDTO.
     * </p>
     *
     * @param wgsDataDTO - Contains the input params to get WGS data.
     * @return           - Returns a SuccessResponse containing a map of calculated WGS data for the patient
     */
    Map<String, Object> getPatientWgsData(WgsDataDTO wgsDataDTO);

}

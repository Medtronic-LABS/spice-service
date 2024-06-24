package com.mdtlabs.coreplatform.spiceservice.patient.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
     * Creates a Patient resource in a FHIR Bundle by using patient id.
     *
     * @param request The RequestDTO object containing the Patient data.
     * @return The ID of the created Patient resource.
     */
    @PostMapping("/create")
    public ResponseEntity<String> createPatientByPatientId(@RequestBody RequestDTO request) {
        return ResponseEntity.ok().body(patientService.createPatientByPatientId(request));
    }

    /**
     * Get patient list
     *
     * @param patientRequestDTO - PatientRequest Entity
     * @return PatientRequest Entity
     */
    @PostMapping("/list")
    public SuccessResponse<Map<String, Object>> getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return new SuccessResponse<>(SuccessCode.PATIENT_SEARCH,
                patientService.getPatientList(patientRequestDTO), HttpStatus.OK);
    }

    /**
     * Search patient
     *
     * @param patientRequestDTO - PatientRequest Entity
     * @return PatientRequest Entity
     */
    @PostMapping("/search")
    public SuccessResponse<Map<String, Object>> searchPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return new SuccessResponse<>(SuccessCode.PATIENT_SEARCH, patientService.searchPatient(patientRequestDTO), HttpStatus.OK);
    }

    /**
     * Get a patientDTO form FHIR DB.
     *
     * @param patientDTO - patientDTO dto
     * @return patientDTO Entity
     */
    @PostMapping("/patientDetails")
    public SuccessResponse<PatientDetailsDTO> getPatientDetails(@RequestBody PatientDTO patientDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT, patientService.getPatientDetails(patientDTO), HttpStatus.OK);
    }

    /**
     * Get Patient Status by PatientId
     * @param requestDTO patient Id
     * @return List of Patient Status
     */
    @PostMapping("/patient-status")
    public SuccessResponse<Map<String, Object>> getPatientStatus(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT_STATUS, patientService.getPatientStatus(requestDTO), HttpStatus.OK);
    }

    /**
     * Update Patient Status by PatientId
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    @PostMapping("/update-patient-status")
    public SuccessResponse<Boolean> updatePatientStatus(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.UPDATED_PATIENT_STATUS,
                patientService.updateStatusOfServiceRequest(requestDTO), HttpStatus.OK);
    }

    /**
     * Get Patient Referral Ticket by PatientId
     * @param requestDTO patient Id
     * @return List of Tickets
     */
    @PostMapping("/referral-tickets")
    public SuccessResponse<ReferralTicketDTO> getReferralTicket(@RequestBody RequestDTO requestDTO) {
        List<ReferralTicketDTO> referralTicketDTOS = patientService.getReferralTickets(requestDTO);
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT_TICKETS, !referralTicketDTOS.isEmpty() ?
                referralTicketDTOS.getFirst() : null, HttpStatus.OK);
    }

    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    @PostMapping("/referral-tickets/create")
    public SuccessResponse<ReferralDetailsDTO> createReferralTicket(@RequestBody ReferralDetailsDTO referralTicketDTO) {
        return new SuccessResponse<>(SuccessCode.REFERRAL_TICKET_SAVE, patientService.createReferralTicket(referralTicketDTO)
        , HttpStatus.OK);
    }

    /**
     * Creates patient Diagnosis.
     * 
     * @param diagnosis
     * @return SuccessResponse<Boolean>
     */
    @PostMapping("/confirm-diagnosis")
    public SuccessResponse<Boolean> updatePatientDiagnosis(@RequestBody DiagnosisDTO diagnosis) {
        patientService.createDiagnosis(diagnosis);
        return new SuccessResponse<>(SuccessCode.PATIENT_DIAGNOSIS, HttpStatus.OK);
    }

    /**
     * Gets patient Diagnosis.
     * 
     * @param request
     * @return SuccessResponse<Boolean>
     */
    @PostMapping("/diagnosis-details")
    public SuccessResponse<DiseaseDTO> getPatientDiagnosis(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.PATIENT_DIAGNOSIS, patientService.getPatientDiagnosis(request), HttpStatus.OK);
    }

    /**
     * Get patient pregnancy information by villages
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    @PostMapping("/pregnancy/info")
    public List<PregnancyInfo> getPregnancyInfoByVillages(@RequestBody RequestDTO request) {
        return patientService.getPregnancyInfoByVillages(request);
    }
}

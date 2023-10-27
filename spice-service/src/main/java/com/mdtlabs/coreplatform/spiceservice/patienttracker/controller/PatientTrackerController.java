package com.mdtlabs.coreplatform.spiceservice.patienttracker.controller;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.annotations.TenantValidation;
import com.mdtlabs.coreplatform.common.model.dto.spice.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientTrackerDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;

/**
 * <p>
 * This class is a controller class to perform operation on Patient Tracker
 * entity.
 * </p>
 * 
 * @author Karthick Murugesan created on Feb 06, 2023
 */
@RestController
@RequestMapping("/patient")
public class PatientTrackerController {

    @Autowired
    private PatientTrackerService patientTrackerService;
    
    private ModelMapper modelMapper = new ModelMapper();

    /**
     * <p>
     * This method is used to add a new patient tracker.
     * </p>
     *
     * @param patientTracker - entity
     * @return PatientTracker Entity.
     */
    @PostMapping
    @TenantValidation
    public SuccessResponse<PatientTracker> addPatientTracker(@RequestBody PatientTrackerDTO patientTrackerDto) {
        patientTrackerService.addOrUpdatePatientTracker(modelMapper.map(patientTrackerDto, PatientTracker.class));
        return new SuccessResponse<>(SuccessCode.PATIENT_TRACKER_SAVE, HttpStatus.CREATED);
    }

    /**
     * <p>
     * This method is used to retrieve single patient tracker using
     * patientTrackerId.
     * </p>
     *
     * @param patientTrackerId - patient tracker id
     * @return PatientTracker Entity
     */
    @GetMapping("/{id}")
    public SuccessResponse<PatientTracker> getPatientTrackerById(
        @PathVariable(value = Constants.ID) long patientTrackerId) {
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_TRACKER,
                patientTrackerService.getPatientTrackerById(patientTrackerId), HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to update confirm diagnosis details to the patient.
     * </p>
     *
     * @param confirmDiagnosis - entity
     * @return ConfirmDiagnosisDTO - entity
     */
    @PatchMapping("/confirm-diagnosis/update")
    @TenantValidation
    public SuccessResponse<ConfirmDiagnosisDTO> updateConfirmDiagnosis(
        @RequestBody ConfirmDiagnosisDTO confirmDiagnosis) {
        return new SuccessResponse<>(SuccessCode.CONFIRM_DIAGNOSIS_UPDATE,
                patientTrackerService.updateConfirmDiagnosis(confirmDiagnosis), HttpStatus.OK);
    }
    
    /**
     * <p>
     * This method is used to retrieve single patient tracker using
     * qr code.
     * </p>
     *
     * @param qrCode - qr code
     * @return PatientTracker Entity
     */
    @PostMapping("/qr-code")
    public SuccessResponse<PatientTracker> getPatientTrackerByQrCode(
        @RequestBody String qrCode) {
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_TRACKER,
                patientTrackerService.getPatientTrackerByQrCode(qrCode), HttpStatus.OK);
    }
    
    /**
     * <p>
     * This method is used to update pregnancy ANC risk status to the patient.
     * </p>
     *
     * @param requestDto - RequestDTO
     * @return Boolean - boolean
     */
    @PatchMapping("/pregnancy-anc-risk/update")
    @TenantValidation
    public SuccessResponse<Boolean> updatePregnancyANCRisk(
        @RequestBody RequestDTO requestDto) {
        return new SuccessResponse<>(SuccessCode.PREGNANCY_ANC_RISK_UPDATE,
                patientTrackerService.updatePregnancyANCRisk(requestDto), HttpStatus.OK);
    }   
    
    @PostMapping("/medical-review-date/update")
    public SuccessResponse<String> updateNextMedicalReviewDate(
        @RequestBody PatientTrackerDTO patientTrackerDTO) {
        patientTrackerService.updateNextMedicalReviewDate(patientTrackerDTO);
        return new SuccessResponse<>(SuccessCode.MEDICAL_REVIEW_DATE_UPDATE, HttpStatus.OK);
    }
    
    /**
     * <p>
     * This method is used to validate the qr code.
     * </p>
     *
     * @param requestDTO - it contains the qr code to validate
     * @return the validated qr code.
     */
    @PostMapping("/validate-qr-code")
    public SuccessResponse<String> validateQrCode(@RequestBody PatientRequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.VALID_QR_CODE,
                patientTrackerService.validateQrCode(requestDTO.getQrCode()), HttpStatus.OK);
    }
}

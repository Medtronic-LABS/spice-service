package com.mdtlabs.coreplatform.spiceservice.patienttracker.service;

import java.util.Date;
import java.util.List;

import com.mdtlabs.coreplatform.common.model.dto.spice.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MyPatientListDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientTrackerDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ResponseListDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SearchPatientListDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.BpLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;

/**
 * <p>
 * This is an interface to perform any actions in patient tracker related
 * entities.
 * </p>
 *
 * @author Karthick Murugesan created on Feb 06, 2023
 *
 */
public interface PatientTrackerService {

    /**
     * <p>
     * This method adds or update a patient tracker.
     * </p>
     *
     * @param patientTracker - entity
     * @return PatientTracker Entity
     */
    public PatientTracker addOrUpdatePatientTracker(PatientTracker patientTracker);

    /**
     * <p>
     * This method fetches a patient tracker by id.
     * </p>
     *
     * @param patientTrackerId - patient tracker id
     * @return PatientTracker Entity
     */
    public PatientTracker getPatientTrackerById(long patientTrackerId);

    /**
     * <p>
     * This method is used to update patient tracker for bp log.
     * </p>
     *
     * @param patientTrackerId     - patient tracker id
     * @param bpLog                - entity
     * @param nextBpAssessmentDate - next bp assessment date
     */
    public void updatePatientTrackerForBpLog(long patientTrackerId, BpLog bpLog, Date nextBpAssessmentDate);

    /**
     * <p>
     * This method is used to update patient tracker for glucose log.
     * </p>
     *
     * @param patientTrackerId     - patient tracker id
     * @param glucoseLog           - entity
     * @param nextBgAssessmentDate - next bg assessment date
     */
    public void updatePatientTrackerForGlucoseLog(long patientTrackerId, GlucoseLog glucoseLog,
        Date nextBgAssessmentDate);

    /**
     * <p>
     * This method is used to get patient tracker by national id.
     * </p>
     *
     * @param searchNationalId - national id
     * @param booleanFalse
     * @return PatientTracker - entity
     */
    public PatientTracker findByNationalIdIgnoreCaseAndCountryIdAndIsDeleted(String searchNationalId, Long country, boolean booleanFalse);

    /**
     * <p>
     * This method is used to list the patient details.
     * </p>
     *
     * @param patientRequestDto - entity
     * @return Map - patient list map
     */
    public ResponseListDTO<MyPatientListDTO> listMyPatients(PatientRequestDTO patientRequestDto);

    /**
     * <p>
     * This method is used to search the patient with fields like national id,
     * program id etc.
     * </p>
     *
     * @param patientRequestDto entity
     * @return Map - patient map
     */
    public ResponseListDTO<SearchPatientListDTO> searchPatients(PatientRequestDTO patientRequestDto);

    /**
     * <p>
     * This method is used to get the patients list with advance search.
     * </p>
     *
     * @param patientRequestDto - entity
     * @return Map - patient map
     */
    public ResponseListDTO<MyPatientListDTO> patientAdvanceSearch(PatientRequestDTO patientRequestDto);

    /**
     * <p>
     * Updates isLabTestReferred based on lab tests referred to a patient.
     * </p>
     *
     * @param patientTrackId    PatientTrackId
     * @param tenantId          tenantId
     * @param isLabTestReferred isLabTestReferred field
     */
    void updatePatientTrackerLabtestReferral(long patientTrackId, Long tenantId, boolean isLabTestReferred);

    /**
     * <p>
     * Update confirm diagnosis details to the patient.
     * </p>
     *
     * @param confirmDiagnosis - entity
     * @return ConfirmDiagnosisDTO - entity
     */
    public ConfirmDiagnosisDTO updateConfirmDiagnosis(ConfirmDiagnosisDTO confirmDiagnosis);

    /**
     * <p>
     * This method is used to update fill prescription.
     * </p>
     *
     * @param id                     - fill prescription id
     * @param isMedciationPrescribed - true or false
     * @param lastAssessmentDate     - last assessment date
     * @param nextMedicalReviewDate  - next medical review date
     */
    public void updateForFillPrescription(Long id, boolean isMedciationPrescribed, Date lastAssessmentDate,
        Date nextMedicalReviewDate);

    /**
     * <p>
     * Gets a patient tracker based on tenant id and status.
     * </p>
     *
     * @param id              - patient tracker id
     * @param tenantId        - tenant id
     * @param status          - patient status
     * @return PatientTracker - patient tracker entity 
     */
    public PatientTracker getPatientTrackerByIdAndStatus(Long id, Long tenantId, String status);

    /**
     * <p>
     * Gets a patient tracker based on qr code.
     * </p>
     *
     * @param qrCode          - qr code
     * @return PatientTracker - patient tracker entity 
     */
    public List<PatientTracker> getPatientTrackerByQrCode(String qrCode);

    /**
     * Reset Mental health details in Patient Tracker.
     *
     * @param patientTracker - entity
     */
    public void resetMentalHealthDetails(PatientTracker patientTracker);

    /**
     * <p>
     * This method is used to update pregnancy ANC risk status to the patient.
     * </p>
     *
     * @param requestDto - RequestDTO
     * @return Boolean - boolean
     */
	public Boolean updatePregnancyANCRisk(RequestDTO requestDto);
	
	/**
	 * <p>
	 * This method is used to update next medical review date.
	 * </p>
	 *
	 * @param patientTrackerDTO
	 */
	public void updateNextMedicalReviewDate(PatientTrackerDTO patientTrackerDTO);
	
	/**
	 * <p>
	 * Method to validate the qr code that already exist or not.
	 * </p>
	 * @param qrCode
	 * @return
	 */
	public String validateQrCode(String qrCode);

}

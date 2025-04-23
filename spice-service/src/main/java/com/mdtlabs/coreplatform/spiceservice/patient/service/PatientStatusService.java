package com.mdtlabs.coreplatform.spiceservice.patient.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientStatusRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * This class is a service class to perform operation on Patient status
 * operations.
 * </p>
 *
 * @author Praveen created on Apr 24, 2025
 */
public interface PatientStatusService {
    /**
     * Save patient status in patient status table
     *
     * @param patientStatusRequest - Patient status DTO
     */
    void savePatientStatus(PatientStatusRequestDTO patientStatusRequest);

    /**
     * Get patient status from patient status table
     *
     * @param requestDTO - Request DTO
     * @return Map<String, Object>
     */
    Map<String, Object> getPatientStatus(RequestDTO requestDTO);

    /**
     * Save patient status in patient status table
     *
     * @param assessmentDTO - Assessment DTO
     */
    void savePatientStatus(AssessmentDTO assessmentDTO);

    /**
     * Save family planning patient status in patient status table
     *
     * @param assessmentDTO - Patient status DTO
     */
    void saveFamilyPlanningStatus(AssessmentDTO assessmentDTO);

    /**
     * Save patient status in patient status table
     *
     * @param followUp     - Follow up DTO
     * @param callRegister - Call register entity
     */
    void savePatientStatus(FollowUpDTO followUp, CallRegister callRegister);

    /**
     * Save patient status in patient status table
     *
     * @param summaryDTO - Summary DTO
     */
    void savePatientStatus(GeneralMedicalReviewSummaryDTO summaryDTO);

    /**
     * Save patient status in patient status table
     *
     * @param encounterDetailsDTO - Encounter details DTO
     */
    void saveFamilyPlanningStatus(EncounterDetailsDTO encounterDetailsDTO);

    /**
     * Save patient status in patient status table
     *
     * @param referralDetailsDTO - Referral details DTO
     */
    void savePatientStatus(ReferralDetailsDTO referralDetailsDTO);

    /**
     * Close patient status in patient status table
     *
     * @param memberId        Member ID
     * @param userId          User ID
     * @param encounterTypes  A list of referral ticket type used to filter follow-ups.
     * @param patientStatuses A list of patient statuses
     * @param encounterName   Encounter name
     * @param reason          An optional reason
     */
    void closePatientStatus(String memberId, Long userId, List<String> encounterTypes, List<String> patientStatuses,
                            String encounterName, String reason);
}

package com.mdtlabs.coreplatform.spiceservice.patient.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientStatusRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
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

    /**
     * Persists every patient_status row a {@link PatientStatusBatch}'s calls modified or created,
     * in one saveAll. A batch that was never touched (the assessment type never called
     * {@link #closePatientStatus}/{@link #savePatientStatus} while it was active) does nothing -
     * no read ever happened for it either, so there is nothing to write.
     *
     * @param batch a batch constructed with {@code new PatientStatusBatch(memberId)} and set via
     *              {@link PatientStatusBatchContextHolder#set}
     */
    void flush(PatientStatusBatch batch);
}

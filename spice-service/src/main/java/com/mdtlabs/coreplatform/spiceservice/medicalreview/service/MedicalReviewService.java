package com.mdtlabs.coreplatform.spiceservice.medicalreview.service;

import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.UnderFiveIccmDTO;

/**
 * <p>
 * This class is a service class to perform operation on MedicalReviewService
 * operations.
 * </p>
 *
 * @author Nandhakumar created on Mar 28, 2024
 */
public interface MedicalReviewService {

    /**
     * Create General Medical Review
     * @param generalMedicalReviewDTO Medical Review Details
     * @return GeneralMedicalReviewDTO
     */
    GeneralMedicalReviewDTO createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO);

    /**
     * Get Medical Review Summary
     * @param requestDTO EncounterId
     * @return Summary Details
     */
    GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(RequestDTO requestDTO);

    /**
     * Create General Medical Review summary
     * @param summaryDTO Medical Review Details
     * @return GeneralMedicalReviewDTO
     */
    GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO);

    /**
     * Creates iccm medical review for under two months
     * 
     * @param iccmdto
     * @return Map<String, String> response 
     */
    Map<String, String> createICCMUnder2months(UnderFiveIccmDTO iccmdto);

    /**
     * Gets a medical review details of under two months.
     * 
     * @param requestDTO
     * @return Map<String, Object>
     */    
    Map<String, Object> getIccmUnder2MSummary(MedicalReviewRequestDTO requestDTO);

    /**
     * Creates iccm medical review for two months to five years.
     * 
     * @param iccmdto
     * @return Map<String, String> response 
     */
    Map<String, String> createICCMUnder5Years(UnderFiveIccmDTO iccmdto);

    /**
     * Gets a medical review details of two months to five years.
     * 
     * @param requestDTO
     * @return Map<String, Object>
     */ 
    Map<String, Object> getIccmUnder5YSummary(MedicalReviewRequestDTO requestDTO);
}

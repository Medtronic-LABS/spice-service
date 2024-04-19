package com.mdtlabs.coreplatform.spiceservice.medicalreview.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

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

}

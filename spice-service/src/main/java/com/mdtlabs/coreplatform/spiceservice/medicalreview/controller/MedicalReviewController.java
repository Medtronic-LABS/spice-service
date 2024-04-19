package com.mdtlabs.coreplatform.spiceservice.medicalreview.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.MedicalReviewService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@RestController
@RequestMapping(value = "/medical-review")
@Validated
public class MedicalReviewController {

    @Autowired
    private MedicalReviewService medicalReviewService;


    /**
     * create medical Review
     * @param requestDTO patient id and Details
     * @return MedicalReviewId
     */
    @PostMapping("/iccm-general/create")
    public SuccessResponse<GeneralMedicalReviewDTO> createGeneralMedicalReview(@RequestBody GeneralMedicalReviewDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.MEDICAL_REVIEW_CREATED,
                medicalReviewService.createGeneralMedicalReview(requestDTO) , HttpStatus.OK);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/iccm-general/details")
    public SuccessResponse<GeneralMedicalReviewSummaryDetailsDTO> getMedicalReviewDetails(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_MEDICAL_REVIEW_DETAILS,
                medicalReviewService.getGeneralMedicalReviewDetails(requestDTO) , HttpStatus.OK);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/summary-create")
    public SuccessResponse<GeneralMedicalReviewSummaryDTO> createSummaryDetails(@RequestBody GeneralMedicalReviewSummaryDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.MEDICAL_REVIEW_CREATED,
                medicalReviewService.saveSummaryDetails(requestDTO) , HttpStatus.OK);
    }
}


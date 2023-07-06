package com.mdtlabs.coreplatform.spiceservice.medicalreview.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.common.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.annotations.TenantValidation;
import com.mdtlabs.coreplatform.common.model.dto.spice.CommonRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.medicalreview.service.MedicalReviewService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * This class is a controller class to perform operation on MedicalReview
 * entity.
 *
 * @author Karthick Murugesan created on Feb 06, 2023
 */
@RestController
@RequestMapping(value = "/medical-review")
public class MedicalReviewController {

    @Autowired
    private MedicalReviewService medicalReviewService;

    /**
     * This method is used to add a medical review.
     *
     * @param medicalReviewDto - entity
     * @return medicalReviewDTO Entity.
     */
    @PostMapping("/create")
    @TenantValidation
    public SuccessResponse<MedicalReviewDTO> addMedicalReview(@RequestBody MedicalReviewDTO medicalReviewDto) {
        medicalReviewService.addMedicalReview(medicalReviewDto);
        return new SuccessResponse<>(SuccessCode.MEDICAL_REVIEW_SAVE, HttpStatus.CREATED);
    }

    /**
     * This method is used to get medical review summary.
     *
     * @param request - request dto
     * @return MedicalReviewResponseDto - success response
     */
    @PostMapping("/summary")
    @TenantValidation
    public SuccessResponse<MedicalReviewResponseDTO> getMedicalReviewSummary(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_MEDICAL_REVIEW_SUMMARY,
                medicalReviewService.getMedicalReviewSummaryHistory(request), HttpStatus.OK);
    }

    /**
     * Gets medical review list.
     *
     * @param medicalReviewList - request dto
     * @return MedicalReviewResponseDTO - entity
     */
    @PostMapping("/list")
    @TenantValidation
    public SuccessResponse<MedicalReviewResponseDTO> getMedicalReviewList(@RequestBody RequestDTO medicalReviewList) {
        return new SuccessResponse<>(SuccessCode.GET_MEDICAL_REVIEW_LIST,
                medicalReviewService.getMedicalReviewHistory(medicalReviewList), HttpStatus.OK);
    }

    /**
     * Gets medical review count.
     *
     * @param request - request dto
     * @return SuccessResponse - response
     */
    @PostMapping("/count")
    @TenantValidation
    public SuccessResponse<Map<String, Integer>> getMedicalReviewCount(@RequestBody RequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_MEDICAL_REVIEW_COUNT,
                medicalReviewService.getPrescriptionAndLabtestCount(request), HttpStatus.OK);
    }

    /**
     * Used to get instructions
     * @return SuccessResponse - response
     */
    @GetMapping("/get-instructions")
    @TenantValidation
    public SuccessResponse<Map<String, List<String>>> getInstruction() {
        Map<String, List<String>>  instrctions = new HashMap<>();
        instrctions.put(Constants.INSTRUCTIONS, medicalReviewService.getInstruction());
        return new SuccessResponse<>(SuccessCode.GET_INSTRUCTION_SUCCESS, instrctions, HttpStatus.OK);
    }

    /**
     * <p>
     * Used to Update Patient Nutrition Lifestyle and Patient Psychology by its Patient Track id and
     * Patient Visit id.
     * </p>
     *
     * @param request
     * @return PatientNutritionLifestyle entity
     */
    @PutMapping("/update-view-status")
    @TenantValidation
    public SuccessResponse<Boolean> updateViewCount(@RequestBody CommonRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.NOTIFICATION_UPDATE_VIEW,
                medicalReviewService.updateViewCount(request), HttpStatus.OK);
    }
}

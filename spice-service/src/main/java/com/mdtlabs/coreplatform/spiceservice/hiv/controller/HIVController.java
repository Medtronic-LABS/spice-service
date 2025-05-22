package com.mdtlabs.coreplatform.spiceservice.hiv.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.ViralLoadDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.hiv.service.HIVService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * Controller for managing HIV-related operations.
 * <p>
 * Provides REST endpoints for creating and retrieving HIV screenings and medical reviews.
 * It interacts with the {@link HIVService} to perform these operations.
 * </p>
 *
 * @author Jayarathinam P
 * Created on May 06, 2025.
 */
@RestController
@RequestMapping(value = "/hiv")
public class HIVController {

    private final HIVService hivService;

    public HIVController(HIVService hivService) {
        this.hivService = hivService;
    }

    /**
     * Creates a new HIV screening.
     * <p>
     * Accepts a {@link HIVScreeningDTO} object as input and returns the created screening details.
     * </p>
     *
     * @param hivScreeningDTO The HIV screening details.
     * @return ResponseEntity containing the created {@link HIVScreeningDTO}.
     */
    @PostMapping("/screening/create")
    public SuccessResponse<Map<String, String>> createScreening(@RequestBody HIVScreeningDTO hivScreeningDTO) {
        return new SuccessResponse<>(SuccessCode.HIV_SCREENING_CREATED,
                hivService.createScreening(hivScreeningDTO), HttpStatus.OK);
    }

    /**
     * Retrieves the details of a specific HIV screening.
     * <p>
     * Accepts a {@link RequestDTO} object containing the screening ID and returns the screening details.
     * </p>
     *
     * @param requestDTO The request containing the screening ID.
     * @return ResponseEntity containing the {@link HIVScreeningSummaryDTO}.
     */
    @PostMapping("/screening/detail")
    public SuccessResponse<HIVScreeningSummaryDTO> screeningDetail(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_HIV_SCREENING_DETAILS,
                hivService.screeningDetail(requestDTO), HttpStatus.OK);
    }


    /**
     * Retrieves the details of CD4 tests.
     * <p>
     * Accepts a {@link RequestDTO} object containing the patient reference and returns the CD4 test details.
     * </p>
     *
     * @param requestDTO The request containing the patient reference.
     * @return ResponseEntity containing a list of {@link ObservationDTO}.
     */
    @PostMapping("/cd4-details")
    public SuccessResponse<List<ObservationDTO>> getCD4Details(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_CD4_DETAILS, hivService.getCD4Details(requestDTO), HttpStatus.OK);
    }

    /**
     * Retrieves the details of opportunistic infections.
     * <p>
     * Accepts a {@link RequestDTO} object containing the patient reference and returns the opportunistic infection details.
     * </p>
     *
     * @param requestDTO The request containing the patient reference.
     * @return ResponseEntity containing the {@link OpportunisticInfectionsDTO}.
     */
    @PostMapping("/opportunistic-infection-details")
    public SuccessResponse<OpportunisticInfectionsDTO> getOpportunisticInfections(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_HIV_OPPORTUNISTIC_INFECTION_DETAILS,
                hivService.getOpportunisticInfections(requestDTO), HttpStatus.OK);
    }

    /**
     * Creates a new HIV medical review.
     * <p>
     * Accepts a {@link HIVMedicalReviewDTO} object as input and returns the created medical review details.
     * </p>
     *
     * @param hivMedicalReviewDTO The HIV medical review details.
     * @return ResponseEntity containing the created {@link HIVMedicalReviewDTO}.
     */
    @PostMapping("/medical-review/create")
    public SuccessResponse<Map<String, String>> createHIVMedicalReview(@RequestBody HIVMedicalReviewDTO hivMedicalReviewDTO){
        return new SuccessResponse<>(SuccessCode.MEDICAL_REVIEW_CREATED,
                hivService.createHIVMedicalReview(hivMedicalReviewDTO), HttpStatus.OK);
    }

    /**
     * Retrieves the details of a specific HIV medical review.
     * <p>
     * Accepts a {@link RequestDTO} object containing the medical review ID and returns the medical review details.
     * </p>
     *
     * @param requestDTO The request containing the medical review ID.
     * @return ResponseEntity containing the {@link HIVMedicalReviewSummaryDTO}.
     */
    @PostMapping("/medical-review/details")
    public SuccessResponse<HIVMedicalReviewSummaryDTO> getMedicalReviewDetails(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_MEDICAL_REVIEW_DETAILS,
                hivService.getMedicalReviewDetails(requestDTO), HttpStatus.OK);
    }

    /**
     * Retrieves the details of viral load tests.
     * <p>
     * Accepts a {@link RequestDTO} object and returns the details of the specified viral load tests.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified viral load tests as a list of {@link ViralLoadDTO} objects.
     */
    @PostMapping("/viral-load/list")
    public SuccessResponse<List<ViralLoadDTO>> getViralLoads(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_VIRAL_LOAD_TEST, hivService.getViralLoads(requestDTO),
                HttpStatus.OK);
    }

    /**
     * Checks if a viral load test is recommended.
     * <p>
     * Accepts a {@link RequestDTO} object containing the patient reference and returns a boolean indicating if the test is needed.
     * </p>
     *
     * @param requestDTO The request containing the patient reference.
     * @return ResponseEntity containing a boolean indicating if the test is needed.
     */
    @PostMapping("/viral-load/recommendation")
    public SuccessResponse<Map<String, Boolean>> isViralLoadTestRecommended(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_VIRAL_LOAD_TEST,
                hivService.isViralLoadTestRecommended(requestDTO), HttpStatus.OK);
    }
}

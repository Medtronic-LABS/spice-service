package com.mdtlabs.coreplatform.spiceservice.hiv.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.ViralLoadDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * Interface for HIV-related service operations.
 * <p>
 * This interface defines the contract for services handling operations related to HIV screenings and medical reviews.
 * It includes methods for creating and retrieving HIV screenings, medical reviews, CD4 details, and opportunistic infections.
 * </p>
 *
 * @author Jayarathinam P
 * Created on May 06, 2025.
 */
public interface HIVService {

    /**
     * Creates a new HIV screening.
     * <p>
     * This method accepts a {@link HIVScreeningDTO} object and returns a map containing the details of the created screening.
     * </p>
     *
     * @param hivScreeningDTO The HIV screening details as a {@link HIVScreeningDTO} object.
     * @return A map containing the details of the created screening.
     */
    Map<String, String> createScreening(HIVScreeningDTO hivScreeningDTO);

    /**
     * Retrieves the details of a specific HIV screening.
     * <p>
     * This method accepts a {@link RequestDTO} object and returns the details of the specified HIV screening.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified HIV screening as a {@link HIVScreeningSummaryDTO} object.
     */
    HIVScreeningSummaryDTO screeningDetail(RequestDTO requestDTO);

    /**
     * Saves CD4 details.
     * <p>
     * This method accepts an {@link ObservationDTO} object and returns the saved CD4 details.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The saved CD4 details as an {@link ObservationDTO} object.
     */
    List<ObservationDTO> getCD4Details(RequestDTO requestDTO);

    /**
     * Retrieves the details of opportunistic infections.
     * <p>
     * This method accepts a {@link RequestDTO} object and returns the details of the specified opportunistic infections.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified opportunistic infections as an {@link OpportunisticInfectionsDTO} object.
     */
    OpportunisticInfectionsDTO getOpportunisticInfections(RequestDTO requestDTO);

    /**
     * Creates a new HIV medical review.
     * <p>
     * This method accepts a {@link HIVMedicalReviewDTO} object and returns a map containing the details of the created medical review.
     * </p>
     *
     * @param hivMedicalReviewDTO The HIV medical review details as a {@link HIVMedicalReviewDTO} object.
     * @return A map containing the details of the created medical review.
     */
    Map<String,String> createHIVMedicalReview(HIVMedicalReviewDTO hivMedicalReviewDTO);

    /**
     * Retrieves the details of a specific HIV medical review.
     * <p>
     * This method accepts a {@link RequestDTO} object and returns the details of the specified HIV medical review.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified HIV medical review as a {@link HIVMedicalReviewSummaryDTO} object.
     */
    HIVMedicalReviewSummaryDTO getMedicalReviewDetails(RequestDTO requestDTO);

    /**
     * Retrieves the details of viral load tests.
     * <p>
     * This method accepts a {@link RequestDTO} object and returns the details of the specified viral load tests.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified viral load tests as a list of {@link ViralLoadDTO} objects.
     */
    List<ViralLoadDTO> getViralLoads(RequestDTO requestDTO);

    /**
     * Checks if a viral load test is recommended.
     * <p>
     * This method accepts a {@link RequestDTO} object and returns a boolean indicating whether a viral load test is recommended.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return A boolean indicating whether a viral load test is recommended.
     */
    Map<String, Boolean> isViralLoadTestRecommended(RequestDTO requestDTO);

}

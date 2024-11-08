package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpCriteria;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller for handling follow-up operations.
 * <p>
 * This controller provides endpoints for creating, updating, and retrieving follow-up records
 * for household members. It interacts with the {@link FollowUpService} to perform these operations.
 * </p>
 *
 * @author Maria Antony
 * Created on April 29, 2024.
 */
@RestController
@RequestMapping(value = "/follow-up")
@Validated
public class FollowUpController {

    private final FollowUpService followUpService;

    public FollowUpController(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    /**
     * Creates a follow-up record for a household member.
     * <p>
     * This endpoint accepts a {@link FollowUpDTO} object as input, sets the first interaction mode to FOLLOW_UP,
     * and calls the follow-up service to create a new follow-up record.
     * </p>
     *
     * @param followUp The follow-up details as a {@link FollowUpDTO} object.
     * @return The created {@link FollowUpDTO} object.
     */
    @PostMapping("/create")
    public FollowUpDTO createFollowUp(@RequestBody FollowUpDTO followUp) {
        followUp.setFirstInteractionMode(InteractionMode.FOLLOW_UP);
        return followUpService.createFollowUp(followUp);
    }

    /**
     * Updates an existing follow-up record for a household member.
     * <p>
     * This endpoint accepts a {@link FollowUpDTO} object as input, sets the last interaction mode to FOLLOW_UP,
     * and calls the follow-up service to update the follow-up record.
     * </p>
     *
     * @param followUp The follow-up details to be updated as a {@link FollowUpDTO} object.
     * @return The updated {@link FollowUpDTO} object.
     */
    @PostMapping("/update")
    public FollowUpDTO updateFollowUp(@RequestBody FollowUpDTO followUp) {
        followUp.setLastInteractionMode(InteractionMode.FOLLOW_UP);
        return followUpService.updateFollowUp(followUp);
    }

    /**
     * Retrieves a list of follow-up records based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link RequestDTO} object containing the criteria for retrieving follow-up records,
     * and returns a list of {@link FollowUpDTO} objects that match the criteria.
     * </p>
     *
     * @param request The criteria for retrieving follow-up records as a {@link RequestDTO} object.
     * @return A list of {@link FollowUpDTO} objects.
     */
    @PostMapping("/list")
    public List<FollowUpDTO> getFollowUpList(@RequestBody RequestDTO request) {
        return followUpService.getFollowUpList(request);
    }

    /**
     * Retrieves the follow-up criteria based on the provided request.
     * <p>
     * This endpoint accepts a {@link RequestDTO} object and returns the {@link FollowUpCriteria} object
     * that contains the criteria for follow-up operations.
     * </p>
     *
     * @param request The request details as a {@link RequestDTO} object.
     * @return The {@link FollowUpCriteria} object.
     */
    @PostMapping("/criteria")
    public FollowUpCriteria getFollowUpCriteria(@RequestBody RequestDTO request) {
        return followUpService.getFollowUpCriteria(request);
    }

    /**
     * This method is used to get patient list for followup.
     *
     * @param patientRequestDTO - patient request dto
     * @return List - list of FollowUpListDTO
     */
    @PostMapping("/screening-followup-list")
    public SuccessResponse<FollowUpDTO> getPatientRequestDTO(@RequestBody PatientRequestDTO patientRequestDTO) {
        ResponseListDTO<FollowUpDTO> response = followUpService.getScreeningFollowUpPatients(patientRequestDTO);
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_LIST, response.getData(), response.getTotalCount(),
                HttpStatus.OK);
    }

    /**
     * This method is used to get patient list for followup after assessment.
     *
     * @param patientTrackerDto - Dto
     * @return List - list of FollowUpListDTO
     */
    @PostMapping("/assessment-followup-list")
    public SuccessResponse<FollowUpDTO> getAssessmentFollowUpPatients(@RequestBody PatientRequestDTO patientTrackerDto) {
        ResponseListDTO<FollowUpDTO> response = followUpService.getAssessmentFollowUpPatients(patientTrackerDto);
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_LIST, response.getData(), response.getTotalCount(),
                HttpStatus.OK);
    }

    /**
     * This method is used to get patient list for followup after medical review.
     *
     * @param patientRequestDTO
     * @return List - list of FollowUpListDTO
     */
    @PostMapping("/lost-to-followup-list")
    public SuccessResponse<FollowUpDTO> getLostToFollowUpPatients(@RequestBody PatientRequestDTO patientRequestDTO) {
        ResponseListDTO<FollowUpDTO> response = followUpService.getLostToFollowUpPatients(patientRequestDTO);
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_LIST, response.getData(), response.getTotalCount(),
                HttpStatus.OK);
    }

    /**
     * This method is used to get patient list for followup after medical review.
     *
     * @param patientRequestDTO
     * @return List - list of FollowUpListDTO
     */
    @PostMapping("/medical-review-followup-list")
    public SuccessResponse<FollowUpDTO> getMedicalReviewFollowUpPatients(
            @RequestBody PatientRequestDTO patientRequestDTO) {
        ResponseListDTO<FollowUpDTO> response = followUpService.getMedicalReviewFollowUpPatients(patientRequestDTO);
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_LIST, response.getData(), response.getTotalCount(),
                HttpStatus.OK);
    }
}

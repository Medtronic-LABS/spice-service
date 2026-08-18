package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.NcdFollowUpService;

/**
 * <p>
 * This class is a controller class to perform the combined NCD follow-up
 * operation: register/enroll a patient and record one or more follow-up
 * visits in a single call. It orchestrates the existing register,
 * visit-create and medical-review-create services; those endpoints are
 * unchanged and remain available for existing callers.
 * </p>
 */
@RestController
@RequestMapping(value = "/patient")
public class NcdFollowUpController {

    private final NcdFollowUpService ncdFollowUpService;

    public NcdFollowUpController(NcdFollowUpService ncdFollowUpService) {
        this.ncdFollowUpService = ncdFollowUpService;
    }

    /**
     * Registers/enrolls the patient and records each {@code medicalReviews[]}
     * entry as a visit + medical review against that patient.
     *
     * @param request the combined patient + follow-up visit payload.
     * @return the resolved patient ids, status and per-entry visit/review references.
     */
    @PostMapping("/ncd-follow-up")
    public SuccessResponse<NcdFollowUpResponseDTO> createNcdFollowUp(@RequestBody NcdFollowUpRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.NCD_FOLLOW_UP_CREATED,
                ncdFollowUpService.createNcdFollowUp(request), HttpStatus.CREATED);
    }

}

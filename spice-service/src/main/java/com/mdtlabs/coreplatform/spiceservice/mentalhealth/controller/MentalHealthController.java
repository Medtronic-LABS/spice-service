package com.mdtlabs.coreplatform.spiceservice.mentalhealth.controller;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.mentalhealth.service.MentalHealthService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * This class is a controller class to perform operation on mental health entity.
 *
 * @author Niraimathi S created on Sept 06, 2024
 * 
 */
@RestController
@RequestMapping("/mentalhealth")
public class MentalHealthController {

    private final MentalHealthService mentalHealthService;

    @Autowired
    public MentalHealthController(MentalHealthService mentalHealthService, ModelMapper mapper) {
        this.mentalHealthService = mentalHealthService;
    }

    /**
     * <p>
     * This method is used to add a new mental health for a patient.
     * </p>
     *
     * @param request {@link AssessmentDTO} - Request Object with mental health questions, answers and Scores.
     * @return {@link SuccessResponse} - SuccessResponse Object with success messages.
     */
    @PostMapping("/create")
    public SuccessResponse<String> createMentalHealth(@RequestBody AssessmentDTO request) {
        mentalHealthService.createMentalHealth(request);
        return new SuccessResponse<>(SuccessCode.MENTAL_HEALTH_SAVE, HttpStatus.CREATED);
    }
}

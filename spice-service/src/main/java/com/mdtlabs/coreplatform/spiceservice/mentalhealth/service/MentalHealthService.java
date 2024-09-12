package com.mdtlabs.coreplatform.spiceservice.mentalhealth.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;

/**
 * This is an interface to perform any actions in mentalHealth related entities.
 *
 * @author Niraimathi S created on Sept 06 07, 2024
 */
public interface MentalHealthService {

    /**
     * <p>
     * This method is used to add a new mental health for a patient.
     * </p>
     *
     * @param request {@link AssessmentDTO} - Request Object with mental health questions, answers and Scores.
     */
    void createMentalHealth(AssessmentDTO request);

}

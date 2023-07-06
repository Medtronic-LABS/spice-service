package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service;

import java.util.List;

import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;

/**
 * This is an interface to perform any actions in Patient Psychology
 * related entities.
 *
 * @author Jeyaharini T A created on June 06, 2023
 *
 */
public interface PatientPsychologyService {

    /**
     * <p>
     * Create a new Patient Psychology.
     * </p>
     * 
     * @param PatientPsychologyRequestDTO
     * @return List of PatientPsychology entity
     */
    public List<PatientPsychology> addPatientPsychology(
    		PatientPsychologyRequestDTO patientPsychologyRequestDTO);

    /**
     * <p>
     * Update the Patient Psychology.
     * </p>
     * 
     * @param patientPsychologyRequestDTO
     * @return List of PatientPsychology entity
     */
    public List<PatientPsychology> updatePatientPsychology(
    		PatientPsychologyRequestDTO patientPsychologyRequestDTO);

    /**
     * <p>
     * Get a patient psychology list.
     * </p>
     * 
     * @param request
     * @return PatientPsychologyResponseDTO
     */
    public List<PatientPsychologyResponseDTO> getPatientPsychologyList(PatientPsychologyRequestDTO request);

    /**
     * <p>
     * Remove the PatientPsychology.
     * </p>
     * 
     * @param patientPsychology
     */
    public void removePatientPsychology(PatientPsychology patientPsychology);

    /**
     * <p>
     * Get the count of reviewed patient psychology
     * </p>
     *
     * @param patientTrackId
     * @return int - count
     */
    public int getPsychologyReviewedCount(Long patientTrackId);
}
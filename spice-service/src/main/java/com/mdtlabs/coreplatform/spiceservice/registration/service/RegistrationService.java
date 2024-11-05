package com.mdtlabs.coreplatform.spiceservice.registration.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientValidationResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * <p>
 * This interface is a service to perform operation on Registration.
 * </p>
 *
 * @author Karthick M created on Aug 05, 2024
 */
public interface RegistrationService {

    /**
     * Register a Patient and member.
     * 
     * @param request
     * @return EnrollmentResponseDTO
     */
    EnrollmentResponseDTO registerPatientAndMember(EnrollmentRequestDTO request);

    /**
     * <p>
     * Validates patient using national-id.
     * </p>
     *
     * @param request the {@link RequestDTO} request object contains Patient ID and patient national ID.
     * @return A {@link PatientValidationResponseDTO} if the patient is valid.
     */
    PatientValidationResponseDTO isPatientRegisteredInRelatedPerson(BioDataDTO request);

}

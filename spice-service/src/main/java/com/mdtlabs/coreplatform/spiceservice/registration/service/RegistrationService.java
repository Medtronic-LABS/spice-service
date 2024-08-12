package com.mdtlabs.coreplatform.spiceservice.registration.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;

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
    
}

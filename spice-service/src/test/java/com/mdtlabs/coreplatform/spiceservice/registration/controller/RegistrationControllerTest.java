package com.mdtlabs.coreplatform.spiceservice.registration.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.registration.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RegistrationControllerTest {

    @InjectMocks
    RegistrationController registrationController;

    @Mock
    RegistrationService registrationService;

    @Test
    public void testRegisterPatientAndMember() {
        registrationController.registerPatientAndMember(new EnrollmentRequestDTO());
        verify(registrationService, times(1)).registerPatientAndMember(new EnrollmentRequestDTO());
    }

    @Test
    public void testValidatePatient() {
        registrationController.validatePatient(new BioDataDTO());
        verify(registrationService, times(1)).isPatientRegisteredInRelatedPerson(new BioDataDTO());
    }
}
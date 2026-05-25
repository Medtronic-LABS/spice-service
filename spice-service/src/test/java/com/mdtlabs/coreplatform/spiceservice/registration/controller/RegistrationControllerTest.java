package com.mdtlabs.coreplatform.spiceservice.registration.controller;


import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientValidationResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.springframework.http.HttpStatus;


import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.registration.service.RegistrationService;

@ExtendWith(MockitoExtension.class)
class RegistrationControllerTest {

    @InjectMocks
    RegistrationController registrationController;

    @Mock
    RegistrationService registrationService;

    @Test
    void testRegisterPatientAndMember() {
        EnrollmentRequestDTO enrollmentRequestDTO = new EnrollmentRequestDTO();

        registrationController.registerPatientAndMember(enrollmentRequestDTO);
        verify(registrationService, times(1)).registerPatientAndMember(enrollmentRequestDTO, null);
    }

    @Test
    void testValidatePatient() {
        PatientValidationResponseDTO mockResponse = new PatientValidationResponseDTO();
        when(registrationService.isPatientRegisteredInRelatedPerson(any(BioDataDTO.class))).thenReturn(mockResponse);

        SuccessResponse<PatientValidationResponseDTO> response = registrationController.validatePatient(new BioDataDTO());
        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.OK,response.getStatusCode() ); ;
    }

    @Test
    void testValidatePatientWhenPatientDetailsNotNull() {
        PatientValidationResponseDTO mockResponse = new PatientValidationResponseDTO();
        mockResponse.setPatientDetails(new BioDataDTO());
        when(registrationService.isPatientRegisteredInRelatedPerson(any(BioDataDTO.class))).thenReturn(mockResponse);

        SuccessResponse<PatientValidationResponseDTO> response = registrationController.validatePatient(new BioDataDTO());
        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.CONFLICT,response.getStatusCode() );
    }
}
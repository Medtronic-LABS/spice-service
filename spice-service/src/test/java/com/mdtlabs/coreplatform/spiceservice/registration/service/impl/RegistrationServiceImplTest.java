package com.mdtlabs.coreplatform.spiceservice.registration.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientValidationResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceImplTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private DataSource dataSource;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @InjectMocks
    private RegistrationServiceImpl registrationService;

    @BeforeEach
    public void setUp() {
        TestDataProvider.init();
    }

    @AfterEach
    public void endUp() {
        TestDataProvider.cleanUp();
    }

    @Test
    public void testRegisterPatientAndMember_NoOrganizationFound() {
        // Setup
        EnrollmentRequestDTO request = new EnrollmentRequestDTO();
        BioDataDTO bioData = new BioDataDTO();
        bioData.setCountry(new BioDataDTO.DataDTO());
        bioData.getCountry().setId(1L);
        request.setBioData(bioData);

        // Mock organization repository to return null
        when(organizationRepository.findByFormDataIdAndFormName(anyLong(), anyString())).thenReturn(null);

        // Call the method and expect an exception
        assertThrows(DataNotFoundException.class, () -> {
            registrationService.registerPatientAndMember(request);
        });

        verify(organizationRepository, times(1)).findByFormDataIdAndFormName(anyLong(), anyString());
    }

    @Test
    public void testIsPatientRegisteredInRelatedPerson() {
        // Setup
        TestDataProvider.getStaticMock();
        BioDataDTO request = new BioDataDTO();
        PatientValidationResponseDTO responseDTO = new PatientValidationResponseDTO();
        when(fhirServiceApiInterface.validatePatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), request)).thenReturn(responseDTO);

        // Call the method
        PatientValidationResponseDTO response = registrationService.isPatientRegisteredInRelatedPerson(request);

        // Verify results
        assertNotNull(response);
        verify(fhirServiceApiInterface, times(1)).validatePatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    @Test
    public void testUpdateVirtualId_NoOrganizationFound() {
        // Setup
        EnrollmentRequestDTO request = new EnrollmentRequestDTO();
        BioDataDTO bioData = new BioDataDTO();
        bioData.setCountry(new BioDataDTO.DataDTO());
        bioData.getCountry().setId(1L);
        request.setBioData(bioData);

        // Mock organization repository to return null
        when(organizationRepository.findByFormDataIdAndFormName(anyLong(), anyString())).thenReturn(null);

        // Call the method and expect an exception
        assertThrows(DataNotFoundException.class, () -> {
            registrationService.registerPatientAndMember(request);
        });
    }
}
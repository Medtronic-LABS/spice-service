package com.mdtlabs.coreplatform.spiceservice.patientmedicalcompliance.service;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientMedicalCompliance;
import com.mdtlabs.coreplatform.spiceservice.patientmedicalcompliance.repository.PatientMedicalComplianceRepository;
import com.mdtlabs.coreplatform.spiceservice.patientmedicalcompliance.service.impl.PatientMedicalComplianceServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
public class PatientMedicalComplianceServiceImplTest {

    @InjectMocks
    private PatientMedicalComplianceServiceImpl medicalComplianceService;
    @Mock
    private PatientMedicalComplianceRepository medicalComplianceRepository;

    @Test
    @DisplayName("AddPatientMedicalCompliancesWithNull Test")
    void addPatientMedicalCompliancesWithNull() {
        //given
        List<PatientMedicalCompliance> medicalComplianceList = null;
        //then
        Assertions.assertThrows(BadRequestException.class,
                () -> medicalComplianceService.addPatientMedicalCompliance(medicalComplianceList));
    }

    @Test
    @DisplayName("AddMedicalCompliance Test")
    void addMedicalCompliance() {
        //given
        List<PatientMedicalCompliance> medicalComplianceList = List.of(TestDataProvider.getPatientMedicalCompliance());
        //when
        when(medicalComplianceRepository.saveAll(medicalComplianceList)).thenReturn(medicalComplianceList);
        //then
        List<PatientMedicalCompliance> actualList = medicalComplianceService
                .addPatientMedicalCompliance(medicalComplianceList);
        Assertions.assertEquals(medicalComplianceList, actualList);
        Assertions.assertEquals(medicalComplianceList.size(), actualList.size());
        Assertions.assertEquals(medicalComplianceList.get(0), actualList.get(0));
    }
}

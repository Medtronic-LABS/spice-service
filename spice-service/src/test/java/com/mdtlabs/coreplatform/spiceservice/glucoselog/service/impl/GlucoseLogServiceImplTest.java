package com.mdtlabs.coreplatform.spiceservice.glucoselog.service.impl;


import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientGlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlucoseLogServiceImplTest {

    @Mock
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @InjectMocks
    private GlucoseLogServiceImpl glucoseLogService;


    @BeforeEach
    public void setup() {
        TestDataProvider.init();
    }

    @AfterEach
    public void close() {
        TestDataProvider.cleanUp();
    }

    @Test
    void testAddGlucoseLog_ValidInput_Success() {
        TestDataProvider.getStaticMock();
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        glucoseLogDTO.setGlucoseValue(Double.valueOf(120));
        glucoseLogDTO.setGlucoseType("Fasting");
        glucoseLogDTO.setGlucoseDateTime(new Date());
        glucoseLogDTO.setGlucoseUnit("mg/dL");
        glucoseLogDTO.setLastMealTime(new Date());

        GlucoseLogDTO result = glucoseLogService.addGlucoseLog(glucoseLogDTO);

        assertNotNull(result);
        verify(fhirServiceApiInterface, times(1)).assessmentCreate(anyString(), anyString(), any(AssessmentDTO.class));
    }

    @Test
    void testAddGlucoseLog_NullInput_ThrowsBadRequestException() {
        assertThrows(BadRequestException.class, () -> glucoseLogService.addGlucoseLog(null));
    }

    @Test
    void testAddGlucoseLog_MissingGlucoseValue_ThrowsBadRequestException() {
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        glucoseLogDTO.setGlucoseType("Fasting");
        glucoseLogDTO.setGlucoseDateTime(new Date());
        glucoseLogDTO.setGlucoseUnit("mg/dL");
        glucoseLogDTO.setLastMealTime(null);

        assertThrows(BadRequestException.class, () -> glucoseLogService.addGlucoseLog(glucoseLogDTO));
    }

    @Test
    void testGetPatientGlucoseLogsWithSymptoms_ValidRequest_Success() {
        TestDataProvider.getStaticMock();
        RequestDTO requestData = new RequestDTO();
        requestData.setMemberId("12345");

        PatientGlucoseLogDTO patientGlucoseLogDTO = new PatientGlucoseLogDTO();
        when(fhirServiceApiInterface.getGlucoseList(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestData))
                .thenReturn(patientGlucoseLogDTO);

        PatientGlucoseLogDTO result = glucoseLogService.getPatientGlucoseLogsWithSymptoms(requestData);

        assertNotNull(result);
        verify(fhirServiceApiInterface, times(1)).getGlucoseList(anyString(), anyString(), any(RequestDTO.class));
    }

    @Test
    void testGetPatientGlucoseLogsWithSymptoms_MissingMemberId_ThrowsDataNotFoundException() {
        RequestDTO requestData = new RequestDTO();

        assertThrows(DataNotFoundException.class, () -> glucoseLogService.getPatientGlucoseLogsWithSymptoms(requestData));
    }

}
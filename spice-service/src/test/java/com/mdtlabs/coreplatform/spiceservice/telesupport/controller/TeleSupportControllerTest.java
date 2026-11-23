package com.mdtlabs.coreplatform.spiceservice.telesupport.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportBioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportCallInfoDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportClinicalInfoDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportPatientRecordDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.telesupport.service.TeleSupportService;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeleSupportControllerTest {

    private static final Long PATIENT_TRACK_ID = 1285L;

    @Mock
    private TeleSupportService teleSupportService;

    @InjectMocks
    private TeleSupportController teleSupportController;

    private TeleSupportPatientRecordDTO patientRecord;

    @BeforeEach
    void setUp() {
        TeleSupportBioDataDTO bioData = new TeleSupportBioDataDTO();
        bioData.setFullName("AFRUZA AKHTER");
        bioData.setFirstName("AFRUZA");
        bioData.setLastName("AKHTER");

        TeleSupportClinicalInfoDTO clinicalInfo = new TeleSupportClinicalInfoDTO();
        clinicalInfo.setVisitDate(new Date());
        clinicalInfo.setVisitPlace("UHC");

        TeleSupportCallInfoDTO callInfo = new TeleSupportCallInfoDTO();
        callInfo.setCallDate(new Date());
        callInfo.setCalledBy("Nurse");

        patientRecord = new TeleSupportPatientRecordDTO();
        patientRecord.setBioData(bioData);
        patientRecord.setLastTenClinicalInformation(new ArrayList<>(List.of(clinicalInfo)));
        patientRecord.setLastTenCallInformation(new ArrayList<>(List.of(callInfo)));
    }

    @Test
    void getPatientRecord_returnsSuccessResponse() {
        RequestDTO request = new RequestDTO();
        request.setPatientTrackId(PATIENT_TRACK_ID);
        request.setType("OVERDUE");
        when(teleSupportService.getPatientRecord(PATIENT_TRACK_ID, "OVERDUE", null)).thenReturn(patientRecord);

        SuccessResponse<TeleSupportPatientRecordDTO> response = teleSupportController.getPatientRecord(request);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(teleSupportService).getPatientRecord(PATIENT_TRACK_ID, "OVERDUE", null);
    }

    @Test
    void getPatientRecord_passesPayloadUpazilaIdToService() {
        RequestDTO request = new RequestDTO();
        request.setPatientTrackId(PATIENT_TRACK_ID);
        request.setType("OVERDUE");
        request.setUpazilaId(4L);
        when(teleSupportService.getPatientRecord(PATIENT_TRACK_ID, "OVERDUE", 4L)).thenReturn(patientRecord);

        teleSupportController.getPatientRecord(request);

        verify(teleSupportService).getPatientRecord(PATIENT_TRACK_ID, "OVERDUE", 4L);
    }
}

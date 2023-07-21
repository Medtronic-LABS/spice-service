package com.mdtlabs.coreplatform.spiceservice.offlinelog.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.offlinelog.repository.OfflineLogRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import java.util.List;

/**
 * <p>
 *  OfflineLogServiceImplTest class used to test all possible positive
 *  and negative cases for all methods and conditions used in OfflineLogServiceImpl class.
 * </p>
 *
 * @author Nandhakumar created on Jun 07, 2023
 */
@ExtendWith(MockitoExtension.class)
class OfflineLogServiceImplTest {

    @InjectMocks
    OfflineLogServiceImpl offlineLogService;

    @Mock
    OfflineLogRepository offlineLogRepository;

    @Mock 
    PatientTrackerService patientTrackerService;

    @Mock
    AssessmentService assessmentService;

    @Test
    void badRequestExceptionError() {
        // then
        assertThrows(BadRequestException.class, () -> {
            offlineLogService.createOfflineLog(null);
        }); 

        OfflineLog offlineLog = new OfflineLog();
        offlineLog.setType(null);
        assertThrows(BadRequestException.class, () -> {
            offlineLogService.createOfflineLog(offlineLog);
        });
    }

    @Test
    void createOfflineLog() {
        // given    
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("TEST");
        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);
        //then
        OfflineLog response = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(response);
        assertEquals(offlineLog, response);
    }

    @Test
    void createOfflineLogTest() {
        // given    
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("ASSESSMENT");
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDto();
        assessmentDTO.setQrCode("Test");
        assessmentDTO.setPatientTrackId(patientTracker.getId());
        assessmentDTO.setIsRegularSmoker(patientTracker.getIsRegularSmoker());
        assessmentDTO.setCvdRiskLevel("Low");
        assessmentDTO.setCvdRiskScore(1);
        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);
        when(patientTrackerService.getPatientTrackerByQrCode("Test")).thenReturn(List.of(patientTracker));
        //then
        OfflineLog response = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(response);
        assertEquals(offlineLog, response);
    }

    @Test
    void createOfflineLogTestError() {
        // given    
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("ASSESSMENT");
        offlineLog.setDetails(new AssessmentDTO());
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);
        when(patientTrackerService.getPatientTrackerByQrCode("Test")).thenReturn(List.of(patientTracker));
        //then
        OfflineLog response = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(response);
        assertEquals(offlineLog, response);
    }

    @Test
    void createOfflineLogTestIndex() {
        // given    
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("ASSESSMENT");
        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);
        when(patientTrackerService.getPatientTrackerByQrCode("Test")).thenReturn(List.of());
        //then
        OfflineLog response = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(response);
        assertEquals(offlineLog, response);
    }
}
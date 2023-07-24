package com.mdtlabs.coreplatform.spiceservice.offlinelog.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.AssessmentResponseDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.offlinelog.repository.OfflineLogRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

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

    @Mock
    RiskAlgorithm riskAlgorithm;

    private void setUpPatientTracker() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();

        // when
        when(patientTrackerService.getPatientTrackerByQrCode("Test")).thenReturn(List.of(patientTracker));
    }

    private void setUpPatientTrackerWithLastAssessmentDate() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        patientTracker.setLastAssessmentDate(new Date("11/11/2016"));

        // when
        when(patientTrackerService.getPatientTrackerByQrCode("Test")).thenReturn(List.of(patientTracker));
    }

    private AssessmentDTO setUpAssessment() {
        // given
        PatientTracker patientTracker = TestDataProvider.getPatientTracker();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDto();
        assessmentDTO.setQrCode("Test");
        assessmentDTO.setPatientTrackId(patientTracker.getId());
        assessmentDTO.setIsRegularSmoker(patientTracker.getIsRegularSmoker());
        assessmentDTO.setCvdRiskLevel("Low");
        assessmentDTO.setCvdRiskScore(1);
        AssessmentResponseDTO assessmentResponseDTO = TestDataProvider.getAssessmentResponseDto();
        return assessmentDTO;
    }

    private void setUpCvdRiskDetails() {
        // given
        Map<String, Object> riskValues = TestDataProvider.getRiskValues();

        // when
        when(riskAlgorithm.getCVDRiskDetails(anyLong(), anyInt(), anyString(), anyDouble(), anyInt(), anyBoolean()))
                .thenReturn(riskValues);
    }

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

        // setup
        setUpPatientTracker();
        AssessmentDTO assessmentDTO = setUpAssessment();
        offlineLog.setDetails(assessmentDTO);
        setUpCvdRiskDetails();

        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);

        //then
        OfflineLog offlineLogResponse = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(offlineLogResponse);
        assertEquals(Constants.SUCCESS, offlineLogResponse.getStatus());
    }

    @Test
    void createOfflineLogWithLoggedDateWithoutAssessmentDate() {
        // given
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("ASSESSMENT");
        offlineLog.setLoggedDateTime(new Date("10/10/2015"));

        // setup
        setUpPatientTracker();
        AssessmentDTO assessmentDTO = setUpAssessment();
        offlineLog.setDetails(assessmentDTO);
        setUpCvdRiskDetails();

        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);

        //then
        OfflineLog offlineLogResponse = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(offlineLogResponse);
        assertEquals(Constants.SUCCESS, offlineLogResponse.getStatus());
    }

    @Test
    void createOfflineLogWithLoggedDateWithAssessmentDate() {
        // given
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("ASSESSMENT");
        offlineLog.setLoggedDateTime(new Date("10/10/2015"));

        // setup
        setUpPatientTrackerWithLastAssessmentDate();
        AssessmentDTO assessmentDTO = setUpAssessment();
        offlineLog.setDetails(assessmentDTO);
        setUpCvdRiskDetails();

        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);

        //then
        OfflineLog offlineLogResponse = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(offlineLogResponse);
        assertEquals(Constants.SUCCESS, offlineLogResponse.getStatus());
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

    @Test
    void createOfflineLogWithNullPatientTracker() {
        // given
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setType("ASSESSMENT");

        //when
        when(offlineLogRepository.save(offlineLog)).thenReturn(offlineLog);
        when(patientTrackerService.getPatientTrackerByQrCode("Test")).thenReturn(null);

        //then
        OfflineLog response = offlineLogService.createOfflineLog(offlineLog);
        assertNotNull(response);
        assertEquals(offlineLog, response);
    }

}
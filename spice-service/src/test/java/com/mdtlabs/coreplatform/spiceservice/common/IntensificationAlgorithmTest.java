package com.mdtlabs.coreplatform.spiceservice.common;

import static org.mockito.Mockito.when;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientLabTestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionPredictionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.Category;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLabTestResult;
import com.mdtlabs.coreplatform.common.model.entity.spice.Prescription;
import com.mdtlabs.coreplatform.common.model.entity.spice.PrescriptionHistory;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.patientlabtest.service.PatientLabTestService;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

@ExtendWith(MockitoExtension.class)
class IntensificationAlgorithmTest {

    @Mock
    private PrescriptionService prescriptionService;

    @Mock
    private GlucoseLogService glucoseLogService;

    @InjectMocks
    private IntensificationAlgorithm intensificationAlgorithm;
    
    @Mock
    private PatientLabTestService patientLabTestService;

    @Test
    void getMedicationSuggestionTest() throws ParseException {
        ReflectionTestUtils.setField(intensificationAlgorithm, "predictionDays", "90");
        Long patientTrackId = 1l;
        List<GlucoseLog> recentBGLogs = new ArrayList<>();

        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);

        PrescriptionPredictionDTO response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        GlucoseLog latestGlucoseLog = TestDataProvider.getGlucoseLog();
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        Prescription prescription = TestDataProvider.getPrescription();
        List<Prescription> prescriptions = List.of(prescription);

        latestGlucoseLog.setGlucoseType(Constants.RBS);
        latestGlucoseLog.setGlucoseValue(11d);
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(null);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        latestGlucoseLog.setGlucoseValue(2d);
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(null);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        latestGlucoseLog.setGlucoseType(Constants.FBS);
        latestGlucoseLog.setGlucoseValue(11d);
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(null);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        latestGlucoseLog.setGlucoseValue(2d);
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(null);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        latestGlucoseLog.setGlucoseType(null);
        latestGlucoseLog.setGlucoseValue(11d);
        latestGlucoseLog.setHba1c(10d);
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(null);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        latestGlucoseLog.setHba1c(10d);
        recentBGLogs = List.of(latestGlucoseLog);
        when(glucoseLogService.getRecentGlucoseLog(patientTrackId)).thenReturn(recentBGLogs);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(null);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(new ArrayList<>());
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        prescription.getMedicationId().setCategory(new Category());
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        prescription.getMedicationId().setCategory(new Category(Constants.CATEGORY_DM));
        PrescriptionHistory prescriptionHistoryOne = TestDataProvider.getPrescriptionHistory();        
        PrescriptionHistory prescriptionHistoryTwo = new PrescriptionHistory();

        Map<Long, List<PrescriptionHistory>> prescriptionHistories = Map.of(prescription.getId(), List.of(prescriptionHistoryOne, prescriptionHistoryTwo));

        when(prescriptionService.getPrescriptionHistoryByPrescriptions(List.of(1l))).thenReturn(prescriptionHistories);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        prescriptionHistoryTwo.setDosageFormName("Tablet");
        when(prescriptionService.getPrescriptionHistoryByPrescriptions(List.of(1l))).thenReturn(prescriptionHistories);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        prescriptionHistoryTwo.setDosageUnitName("mg");
        when(prescriptionService.getPrescriptionHistoryByPrescriptions(List.of(1l))).thenReturn(prescriptionHistories);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        prescriptionHistoryTwo.setDosageUnitValue("15");
        when(prescriptionService.getPrescriptionHistoryByPrescriptions(List.of(1l))).thenReturn(prescriptionHistories);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        prescriptionHistoryTwo.setDosageFrequencyName("OD");
        prescriptionHistoryTwo.setEndDate(new Date());
        prescriptionHistoryTwo.setCreatedAt(new Date());
        when(prescriptionService.getPrescriptionHistoryByPrescriptions(List.of(1l))).thenReturn(prescriptionHistories);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(null, response);

        PrescriptionPredictionDTO actualResponse = new PrescriptionPredictionDTO(recentBGLogs, List.of(new PrescriptionDTO("Aspirin", "15", "mg", "OD", "Tablet")));
        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
        prescriptionHistoryTwo.setMedicationName("Aspirin");
        prescriptionHistoryOne.setEndDate(formatter.parse("12/03/2023"));
        prescriptionHistoryTwo.setCreatedAt(formatter.parse("12/03/2022"));
        when(prescriptionService.getPrescriptionHistoryByPrescriptions(List.of(1l))).thenReturn(prescriptionHistories);
        when(prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId)).thenReturn(prescriptions);
        response = intensificationAlgorithm.getMedicationSuggestion(patientTrackId);
        Assertions.assertEquals(actualResponse, response);

    }

    @Test
    void getIntensificationDetails() {
        TestDataProvider.init();
        List<Map<String, Object>> patientLabTests =  TestDataProvider.getPatientLabTestList();
        PatientLabTestResult patientLabTestResult = TestDataProvider.getPatientLabTestResultData();
        patientLabTestResult.setPatientLabTestId(1L);
        List<PatientLabTestResult> patientLabTestResults = List.of(patientLabTestResult);
        RequestDTO request = new RequestDTO();
        request.setPatientTrackId(1L);
        ReflectionTestUtils.setField(intensificationAlgorithm, "labTestIntensificationList", "HbA1c");
        List<Long> ids = List.of(1L, 2L, 3L);

        TestDataProvider.getStaticMock();
        when(patientLabTestService.getPatientLabTestWithRecommendation(1L, List.of("HbA1c"),
                Constants.BOOLEAN_FALSE)).thenReturn(patientLabTests);
        when(patientLabTestService.getPatientLabTests(ids, Constants.BOOLEAN_FALSE)).thenReturn(patientLabTestResults);
        
        Map<String, List<PatientLabTestDTO>> result = intensificationAlgorithm.getIntensificationDetails(request);
        Assert.assertNotEquals(result, null);
        TestDataProvider.cleanUp();
    } 
}

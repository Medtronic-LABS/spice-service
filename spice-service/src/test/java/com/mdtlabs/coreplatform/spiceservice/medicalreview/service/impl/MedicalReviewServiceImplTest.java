package com.mdtlabs.coreplatform.spiceservice.medicalreview.service.impl;

import tools.jackson.databind.json.JsonMapper;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewCreateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewGlucoseLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewLabTestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewPrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewSymptomsLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NCDMedicalReviewDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MedicalReviewServiceImplTest {

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private BpLogService bpLogService;

    @Mock
    private GlucoseLogService glucoseLogService;

    @Mock
    private InvestigationService investigationService;

    @Mock
    private StaticDataService staticDataService;

    @InjectMocks
    private MedicalReviewServiceImpl medicalReviewService;

    @BeforeEach
    void setup() {
        TestDataProvider.init();
    }

    @AfterEach
    void wrap() {
        TestDataProvider.cleanUp();
    }

    private void stubDownstream() {
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());
        when(investigationService.createOrUpdateInvestigation(any(LabTestRequestDTO.class)))
                .thenReturn(Map.of("id", "labId"));
        when(fhirServiceApiInterface.updateNcdPrescriptionRequest(anyString(), anyString(),
                any(PrescriptionRequestDTO.class))).thenReturn(Map.of("id", "prescriptionId"));
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                anyString(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(Collections.emptyList());
    }

    private MedicalReviewCreateDTO baseRequest() {
        MedicalReviewCreateDTO request = new MedicalReviewCreateDTO();
        request.setMemberReference("538383");
        request.setPatientReference("538385");
        request.setEncounterReference("538409");
        request.setAssessmentOrganizationId("502565");
        request.setVillageId("village1");
        request.setIsPregnant(Boolean.FALSE);
        return request;
    }

    private BpLogDTO bpLog() {
        BpLogDTO bpLog = new BpLogDTO();
        bpLog.setAvgSystolic(130.0);
        bpLog.setAvgDiastolic(88.0);
        return bpLog;
    }

    private MedicalReviewGlucoseLogDTO glucoseLog(String type, Double value, Date date) {
        MedicalReviewGlucoseLogDTO glucoseLog = new MedicalReviewGlucoseLogDTO();
        glucoseLog.setGlucoseType(type);
        glucoseLog.setGlucoseValue(value);
        glucoseLog.setGlucoseUnit("mmol/L");
        glucoseLog.setHba1c(22.0);
        glucoseLog.setGlucoseDate(date);
        return glucoseLog;
    }

    private MedicalReviewLabTestDTO labTest(Long id, String name) {
        MedicalReviewLabTestDTO labTest = new MedicalReviewLabTestDTO();
        labTest.setLabTestId(id);
        labTest.setLabTestName(name);
        labTest.setReferredBy(163L);
        labTest.setIsReviewed(Boolean.FALSE);
        labTest.setPatientLabTestResults(new ArrayList<>());
        return labTest;
    }

    private MedicalReviewPrescriptionDTO prescription() {
        PrescriptionDTO prescription = new PrescriptionDTO();
        prescription.setMedicationId("1");
        prescription.setMedicationName("Paracetamol 500mg");
        prescription.setPrescribedDays(2L);
        MedicalReviewPrescriptionDTO wrapper = new MedicalReviewPrescriptionDTO();
        wrapper.setPrescriptionList(List.of(prescription));
        return wrapper;
    }

    private void assertFullPayloadBpLogCaptured() {
        ArgumentCaptor<BpLogDTO> bpCaptor = ArgumentCaptor.forClass(BpLogDTO.class);
        verify(bpLogService, times(1)).addBpLog(bpCaptor.capture());
        BpLogDTO capturedBp = bpCaptor.getValue();
        assertEquals("538383", capturedBp.getRelatedPersonFhirId());
        assertEquals("538385", capturedBp.getPatientId());
        assertEquals("538409", capturedBp.getEncounterId());
        assertEquals(Constants.MEDICAL_REVIEW, capturedBp.getType());
        assertNotNull(capturedBp.getBpTakenOn());
        assertNotNull(capturedBp.getProvenance());
    }

    private void assertFullPayloadGlucoseLogsCaptured(Date glucoseDate) {
        ArgumentCaptor<GlucoseLogDTO> glucoseCaptor = ArgumentCaptor.forClass(GlucoseLogDTO.class);
        verify(glucoseLogService, times(2)).addGlucoseLog(glucoseCaptor.capture());
        GlucoseLogDTO firstGlucose = glucoseCaptor.getAllValues().get(0);
        assertEquals("fbs", firstGlucose.getGlucoseType());
        assertEquals(22.0, firstGlucose.getGlucoseValue());
        assertEquals(22.0, firstGlucose.getHba1c());
        assertEquals(glucoseDate, firstGlucose.getGlucoseDateTime());
        assertEquals(glucoseDate, firstGlucose.getBgTakenOn());
        assertEquals(Constants.MEDICAL_REVIEW, firstGlucose.getType());
        assertEquals("rbs", glucoseCaptor.getAllValues().get(1).getGlucoseType());
    }

    private void assertFullPayloadLabTestCaptured() {
        ArgumentCaptor<LabTestRequestDTO> labCaptor = ArgumentCaptor.forClass(LabTestRequestDTO.class);
        verify(investigationService, times(1)).createOrUpdateInvestigation(labCaptor.capture());
        LabTestRequestDTO labRequest = labCaptor.getValue();
        assertEquals(2, labRequest.getLabTests().size());
        assertEquals("Fasting Plasma Glucose", labRequest.getLabTests().get(0).getTestName());
        assertEquals("5", labRequest.getLabTests().get(0).getLabTestId());
        assertEquals("502571", labRequest.getLabTests().get(0).getRecommendedBy());
        assertNotNull(labRequest.getLabTests().get(0).getRecommendedOn());
        assertEquals(Constants.MEDICAL_REVIEW, labRequest.getType());
        assertNotNull(labRequest.getEncounter());
    }

    private void assertFullPayloadPrescriptionCaptured() {
        ArgumentCaptor<PrescriptionRequestDTO> prescriptionCaptor =
                ArgumentCaptor.forClass(PrescriptionRequestDTO.class);
        verify(fhirServiceApiInterface, times(1))
                .updateNcdPrescriptionRequest(anyString(), anyString(), prescriptionCaptor.capture());
        PrescriptionRequestDTO prescriptionRequest = prescriptionCaptor.getValue();
        assertEquals(1, prescriptionRequest.getPrescriptions().size());
        assertNull(prescriptionRequest.getSignatureFile());
        assertNotNull(prescriptionRequest.getEncounter());
    }

    private void assertFullPayloadFhirAndFollowUpCalls() {
        verify(fhirServiceApiInterface, times(1)).updateConfirmDiagnosis(anyString(), anyString(),
                any(ConfirmDiagnosisDTO.class));
        verify(fhirServiceApiInterface, times(1)).createNcdMedicalReview(anyString(), anyString(), any());
        verify(fhirServiceApiInterface, times(1)).updateNCDAppointment(anyString(), anyString(), any());
        verify(followUpService, never()).addCallRegister(any(), anyBoolean());
        verify(callRegisterRepository, times(1))
                .findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                        "538383", AppointmentType.MEDICAL_REVIEW);
        verify(callRegisterRepository, never()).saveAll(anyList());
    }

    @Test
    void testCreateMedicalReview_FullPayload_WithProvenance() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setUserId("502571");
        provenance.setSpiceUserId(163L);
        provenance.setOrganizationId("502565");

        Date glucoseDate = new Date();
        MedicalReviewCreateDTO request = baseRequest();
        request.setProvenance(provenance);
        request.setBpLog(bpLog());
        request.setGlucoseLog(List.of(glucoseLog("FBS", 22.0, glucoseDate),
                glucoseLog("RBS", 21.0, glucoseDate)));
        request.setLabTest(List.of(labTest(5L, "Fasting Plasma Glucose"),
                labTest(2L, "Blood Glucose")));
        request.setPrescription(prescription());
        request.setConfirmDiagnosis(List.of(new ConfirmDiagnosisDTO()));
        request.setNextMedicalReviewDate(new Date());

        Map<String, Object> response = medicalReviewService.createMedicalReview(request);

        assertNotNull(response);
        assertFullPayloadBpLogCaptured();
        assertFullPayloadGlucoseLogsCaptured(glucoseDate);
        assertFullPayloadLabTestCaptured();
        assertFullPayloadPrescriptionCaptured();
        assertFullPayloadFhirAndFollowUpCalls();
    }

    @Test
    void testCreateMedicalReview_DerivesProvenance_WhenAbsent() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        MedicalReviewCreateDTO request = baseRequest();
        request.setLabTest(List.of(labTest(5L, "Fasting Plasma Glucose")));

        medicalReviewService.createMedicalReview(request);

        assertNotNull(request.getProvenance());
        assertEquals("502565", request.getProvenance().getOrganizationId());
        assertEquals(1L, request.getProvenance().getSpiceUserId());
        assertNotNull(request.getProvenance().getModifiedDate());
    }

    @Test
    void testCreateMedicalReview_PassesExistingInvestigationIdDownstream() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        MedicalReviewLabTestDTO existingLipids = labTest(1L, "Lipids");
        existingLipids.setId("866901");
        MedicalReviewCreateDTO request = baseRequest();
        request.setLabTest(List.of(existingLipids, labTest(2L, "HbA1c")));

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<LabTestRequestDTO> labCaptor = ArgumentCaptor.forClass(LabTestRequestDTO.class);
        verify(investigationService, times(1)).createOrUpdateInvestigation(labCaptor.capture());
        assertEquals("866901", labCaptor.getValue().getLabTests().get(0).getId());
        assertEquals("1", labCaptor.getValue().getLabTests().get(0).getLabTestId());
        assertNull(labCaptor.getValue().getLabTests().get(1).getId());
    }

    @Test
    void testMedicalReviewLabTestDTO_BindsNumericInvestigationIdSentByMobile() throws Exception {
        MedicalReviewCreateDTO request = JsonMapper.builder().build().readValue(
                "{\"labTest\":[{\"id\":866901,\"labTestId\":1,\"labTestName\":\"Lipids\"}]}",
                MedicalReviewCreateDTO.class);

        assertEquals("866901", request.getLabTest().getFirst().getId());
        assertEquals(1L, request.getLabTest().getFirst().getLabTestId());
    }

    @Test
    void testCreateMedicalReview_MinimalPayload_OnlyNcdReview() {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                anyString(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(Collections.emptyList());

        MedicalReviewCreateDTO request = baseRequest();
        request.setGlucoseLog(new ArrayList<>());

        Map<String, Object> response = medicalReviewService.createMedicalReview(request);

        assertNotNull(response);
        verify(bpLogService, never()).addBpLog(any());
        verify(glucoseLogService, never()).addGlucoseLog(any());
        verify(investigationService, never()).createOrUpdateInvestigation(any());
        verify(fhirServiceApiInterface, never())
                .updateNcdPrescriptionRequest(anyString(), anyString(), any());
        verify(fhirServiceApiInterface, times(1)).createNcdMedicalReview(anyString(), anyString(), any());
        verify(fhirServiceApiInterface, never()).updateNCDAppointment(anyString(), anyString(), any());
    }

    @Test
    void testCreateMedicalReview_CompletesOpenNcdCallRegisters() {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());

        CallRegister openRegister = new CallRegister();
        openRegister.setId(10L);
        openRegister.setMemberId("538383");
        openRegister.setType(AppointmentType.MEDICAL_REVIEW);
        openRegister.setIsCompleted(Boolean.FALSE);
        when(callRegisterRepository.findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                "538383", AppointmentType.MEDICAL_REVIEW))
                .thenReturn(List.of(openRegister));

        MedicalReviewCreateDTO request = baseRequest();

        medicalReviewService.createMedicalReview(request);

        verify(callRegisterRepository, times(1)).saveAll(List.of(openRegister));
        assertEquals(Boolean.TRUE, openRegister.getIsCompleted());
        assertEquals(InteractionMode.MEDICAL_REVIEW, openRegister.getLastInteractionMode());
        assertEquals("538409", openRegister.getEncounterId());
    }

    @Test
    void testCreateMedicalReview_GlucoseTypeNull_Handled() {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());

        MedicalReviewCreateDTO request = baseRequest();
        request.setGlucoseLog(List.of(glucoseLog(null, 22.0, null)));

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<GlucoseLogDTO> glucoseCaptor = ArgumentCaptor.forClass(GlucoseLogDTO.class);
        verify(glucoseLogService, times(1)).addGlucoseLog(glucoseCaptor.capture());
        assertNull(glucoseCaptor.getValue().getGlucoseType());
        assertNotNull(glucoseCaptor.getValue().getBgTakenOn());
    }

    @Test
    void testCreateMedicalReview_UnitsNotSent_DefaultsApplied() {
        MedicalReviewGlucoseLogDTO reading = glucoseLog("fbs", 7.5, null);
        reading.setGlucoseUnit(null);

        GlucoseLogDTO saved = createAndCaptureGlucoseLog(reading);

        assertEquals("mmol/L", saved.getGlucoseUnit());
        assertEquals("%", saved.getHba1cUnit());
    }

    @Test
    void testCreateMedicalReview_BlankUnits_DefaultsApplied() {
        MedicalReviewGlucoseLogDTO reading = glucoseLog("fbs", 7.5, null);
        reading.setGlucoseUnit(" ");
        reading.setHba1cUnit("");

        GlucoseLogDTO saved = createAndCaptureGlucoseLog(reading);

        assertEquals("mmol/L", saved.getGlucoseUnit());
        assertEquals("%", saved.getHba1cUnit());
    }

    @Test
    void testCreateMedicalReview_UnitsSent_Kept() {
        MedicalReviewGlucoseLogDTO reading = glucoseLog("rbs", 126.0, null);
        reading.setGlucoseUnit("mg/dL");
        reading.setHba1cUnit("mmol/mol");

        GlucoseLogDTO saved = createAndCaptureGlucoseLog(reading);

        assertEquals("mg/dL", saved.getGlucoseUnit());
        assertEquals("mmol/mol", saved.getHba1cUnit());
    }

    @Test
    void testCreateMedicalReview_NoReadings_NoUnits() {
        MedicalReviewGlucoseLogDTO reading = new MedicalReviewGlucoseLogDTO();
        reading.setGlucoseType("fbs");

        GlucoseLogDTO saved = createAndCaptureGlucoseLog(reading);

        assertNull(saved.getGlucoseUnit());
        assertNull(saved.getHba1cUnit());
    }

    private GlucoseLogDTO createAndCaptureGlucoseLog(MedicalReviewGlucoseLogDTO reading) {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());
        MedicalReviewCreateDTO request = baseRequest();
        request.setGlucoseLog(List.of(reading));

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<GlucoseLogDTO> glucoseCaptor = ArgumentCaptor.forClass(GlucoseLogDTO.class);
        verify(glucoseLogService, times(1)).addGlucoseLog(glucoseCaptor.capture());
        return glucoseCaptor.getValue();
    }

    @Test
    void testCreateMedicalReview_PrescriptionEmptyList_Skipped() {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());

        MedicalReviewCreateDTO request = baseRequest();
        MedicalReviewPrescriptionDTO emptyPrescription = new MedicalReviewPrescriptionDTO();
        emptyPrescription.setPrescriptionList(new ArrayList<>());
        request.setPrescription(emptyPrescription);

        medicalReviewService.createMedicalReview(request);

        verify(fhirServiceApiInterface, never())
                .updateNcdPrescriptionRequest(anyString(), anyString(), any());
    }

    @Test
    void testCreateMedicalReview_PrescriptionUsesProvenanceDateWhenPrescribedSinceAbsent() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        Date visitDate = new Date(174_000_000_000L);
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setUserId("502571");
        provenance.setSpiceUserId(163L);
        provenance.setOrganizationId("502565");
        provenance.setModifiedDate(visitDate);

        MedicalReviewCreateDTO request = baseRequest();
        request.setProvenance(provenance);
        request.setPrescription(prescription());

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<PrescriptionRequestDTO> prescriptionCaptor =
                ArgumentCaptor.forClass(PrescriptionRequestDTO.class);
        verify(fhirServiceApiInterface, times(1))
                .updateNcdPrescriptionRequest(anyString(), anyString(), prescriptionCaptor.capture());
        assertEquals(visitDate,
                prescriptionCaptor.getValue().getPrescriptions().getFirst().getPrescribedSince());
    }

    @Test
    void testCreateMedicalReview_ConfirmDiagnosisReferencesPreserved() {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());

        ProvenanceDTO diagnosisProvenance = new ProvenanceDTO();
        diagnosisProvenance.setUserId("existing");
        ConfirmDiagnosisDTO diagnosis = new ConfirmDiagnosisDTO();
        diagnosis.setPatientReference("existingPatient");
        diagnosis.setMemberReference("existingMember");
        diagnosis.setProvenanceDTO(diagnosisProvenance);

        MedicalReviewCreateDTO request = baseRequest();
        request.setConfirmDiagnosis(List.of(diagnosis));

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<ConfirmDiagnosisDTO> diagnosisCaptor =
                ArgumentCaptor.forClass(ConfirmDiagnosisDTO.class);
        verify(fhirServiceApiInterface, times(1))
                .updateConfirmDiagnosis(anyString(), anyString(), diagnosisCaptor.capture());
        ConfirmDiagnosisDTO captured = diagnosisCaptor.getValue();
        assertEquals("existingPatient", captured.getPatientReference());
        assertEquals("existingMember", captured.getMemberReference());
        assertEquals("existing", captured.getProvenanceDTO().getUserId());
    }

    private Symptom symptomMaster(Long id, String name, String type, String value) {
        Symptom symptom = new Symptom();
        symptom.setId(id);
        symptom.setName(name);
        symptom.setType(type);
        symptom.setValue(value);
        return symptom;
    }

    private SymptomDTO mobileSymptom(Long id, String name, String type) {
        SymptomDTO symptom = new SymptomDTO();
        symptom.setId(id);
        symptom.setName(name);
        symptom.setType(type);
        return symptom;
    }

    @Test
    void testCreateMedicalReview_SymptomsLog_ResolvesCodesIntoBpLog() {
        List<Symptom> symptomMasters = List.of(
                symptomMaster(149L, "Numbness on side of body/limb", "Hypertension", "numbnessOnSideOfBody/Limb"),
                symptomMaster(146L, "Dizziness upon standing up", "Hypertension", "dizzinessUponStandingUp"));
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());
        when(staticDataService.getSymptoms()).thenReturn(symptomMasters);

        MedicalReviewSymptomsLogDTO symptomsLog = new MedicalReviewSymptomsLogDTO();
        symptomsLog.setCompliance("Yes");
        symptomsLog.setHasSymptoms(Boolean.TRUE);
        symptomsLog.setSymptoms(List.of(
                mobileSymptom(149L, "Numbness on side of body/limb", "Hypertension"),
                mobileSymptom(146L, "Dizziness upon standing up", "Hypertension")));

        MedicalReviewCreateDTO request = baseRequest();
        request.setBpLog(bpLog());
        request.setSymptomsLog(symptomsLog);

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<BpLogDTO> bpCaptor = ArgumentCaptor.forClass(BpLogDTO.class);
        verify(bpLogService, times(1)).addBpLog(bpCaptor.capture());
        List<SymptomDTO> ncdSymptoms = bpCaptor.getValue().getNcdSymptoms();
        assertNotNull(ncdSymptoms);
        assertEquals(2, ncdSymptoms.size());
        assertEquals("numbnessOnSideOfBody/Limb", ncdSymptoms.get(0).getValue());
        assertEquals("Hypertension", ncdSymptoms.get(0).getType());
        assertEquals("dizzinessUponStandingUp", ncdSymptoms.get(1).getValue());
    }

    @Test
    void testCreateMedicalReview_SymptomsLogAbsent_NoSymptomsOnBpLog() {
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createNcdMedicalReview(anyString(), anyString(), any()))
                .thenReturn(new HashMap<>());

        MedicalReviewCreateDTO request = baseRequest();
        request.setBpLog(bpLog());

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<BpLogDTO> bpCaptor = ArgumentCaptor.forClass(BpLogDTO.class);
        verify(bpLogService, times(1)).addBpLog(bpCaptor.capture());
        assertNotNull(bpCaptor.getValue().getNcdSymptoms());
        assertTrue(bpCaptor.getValue().getNcdSymptoms().isEmpty());
        verify(staticDataService, never()).getSymptoms();
    }

    @Test
    void testCreateMedicalReview_TopLevelCvdRisk_ForwardedToNcdMedicalReviewNotBpLog() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        MedicalReviewCreateDTO request = baseRequest();
        BpLogDTO nestedBpLog = bpLog();
        // Legacy clients may still nest CVD under bpLog; must not dual-write with top-level
        nestedBpLog.setCvdRiskLevel("High risk");
        nestedBpLog.setCvdRiskScore(20.0);
        nestedBpLog.setCvdRiskScoreDisplay("20% - High risk");
        request.setBpLog(nestedBpLog);
        request.setCvdRiskLevel("Low risk");
        request.setCvdRiskScore(6.0);
        request.setCvdRiskScoreDisplay("6% - Low risk");

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<BpLogDTO> bpCaptor = ArgumentCaptor.forClass(BpLogDTO.class);
        verify(bpLogService, times(1)).addBpLog(bpCaptor.capture());
        assertNull(bpCaptor.getValue().getCvdRiskLevel());
        assertNull(bpCaptor.getValue().getCvdRiskScore());
        assertNull(bpCaptor.getValue().getCvdRiskScoreDisplay());

        ArgumentCaptor<NCDMedicalReviewDTO> ncdCaptor =
                ArgumentCaptor.forClass(NCDMedicalReviewDTO.class);
        verify(fhirServiceApiInterface, times(1))
                .createNcdMedicalReview(anyString(), anyString(), ncdCaptor.capture());
        assertEquals("Low risk", ncdCaptor.getValue().getCvdRiskLevel());
        assertEquals(6, ncdCaptor.getValue().getCvdRiskScore());
        assertEquals("6% - Low risk", ncdCaptor.getValue().getCvdRiskScoreDisplay());
    }

    @Test
    void testCreateMedicalReview_CvdRiskScoreIsRoundedNotTruncated() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        MedicalReviewCreateDTO request = baseRequest();
        request.setCvdRiskScore(6.7);

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<NCDMedicalReviewDTO> ncdCaptor =
                ArgumentCaptor.forClass(NCDMedicalReviewDTO.class);
        verify(fhirServiceApiInterface, times(1))
                .createNcdMedicalReview(anyString(), anyString(), ncdCaptor.capture());
        assertEquals(7, ncdCaptor.getValue().getCvdRiskScore());
    }

    @Test
    void testCreateMedicalReview_NestedBpLogCvdRisk_ClearedAndNotForwardedToNcd() {
        TestDataProvider.getStaticMock();
        stubDownstream();

        MedicalReviewCreateDTO request = baseRequest();
        BpLogDTO nestedBpLog = bpLog();
        nestedBpLog.setCvdRiskLevel("High risk");
        nestedBpLog.setCvdRiskScore(20.0);
        nestedBpLog.setCvdRiskScoreDisplay("20% - High risk");
        request.setBpLog(nestedBpLog);

        medicalReviewService.createMedicalReview(request);

        ArgumentCaptor<BpLogDTO> bpCaptor = ArgumentCaptor.forClass(BpLogDTO.class);
        verify(bpLogService, times(1)).addBpLog(bpCaptor.capture());
        assertNull(bpCaptor.getValue().getCvdRiskLevel());
        assertNull(bpCaptor.getValue().getCvdRiskScore());
        assertNull(bpCaptor.getValue().getCvdRiskScoreDisplay());

        ArgumentCaptor<NCDMedicalReviewDTO> ncdCaptor =
                ArgumentCaptor.forClass(NCDMedicalReviewDTO.class);
        verify(fhirServiceApiInterface, times(1))
                .createNcdMedicalReview(anyString(), anyString(), ncdCaptor.capture());
        assertNull(ncdCaptor.getValue().getCvdRiskLevel());
        assertNull(ncdCaptor.getValue().getCvdRiskScore());
        assertNull(ncdCaptor.getValue().getCvdRiskScoreDisplay());
    }

    @Test
    void testUpdatePrescribedFacility_Success() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("383597");
        requestDTO.setHealthFacilityId(1297L);

        when(fhirServiceApiInterface.updatePrescribedFacility(any(), any(), any(RequestDTO.class)))
                .thenReturn(Boolean.TRUE);

        boolean result = medicalReviewService.updatePrescribedFacility(requestDTO);

        assertTrue(result);
        ArgumentCaptor<RequestDTO> requestCaptor = ArgumentCaptor.forClass(RequestDTO.class);
        verify(fhirServiceApiInterface).updatePrescribedFacility(any(), any(), requestCaptor.capture());
        assertEquals("1297", requestCaptor.getValue().getProvenance().getOrganizationId());
    }

    @Test
    void testUpdatePrescribedFacility_WithSuppliedModifiedDate_UsesBackdatedReferralDate() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("383597");
        requestDTO.setHealthFacilityId(1297L);
        Date backdatedReferralDate = new Date(1754384400000L); // 2025-08-05T10:00:00Z
        ProvenanceDTO suppliedProvenance = new ProvenanceDTO();
        suppliedProvenance.setModifiedDate(backdatedReferralDate);
        requestDTO.setProvenance(suppliedProvenance);

        when(fhirServiceApiInterface.updatePrescribedFacility(any(), any(), any(RequestDTO.class)))
                .thenReturn(Boolean.TRUE);

        boolean result = medicalReviewService.updatePrescribedFacility(requestDTO);

        assertTrue(result);
        ArgumentCaptor<RequestDTO> requestCaptor = ArgumentCaptor.forClass(RequestDTO.class);
        verify(fhirServiceApiInterface).updatePrescribedFacility(any(), any(), requestCaptor.capture());
        assertEquals(backdatedReferralDate, requestCaptor.getValue().getProvenance().getModifiedDate());
        assertEquals("1297", requestCaptor.getValue().getProvenance().getOrganizationId());
    }

    @Test
    void testUpdatePrescribedFacility_WithoutProvenance_DefaultsModifiedDateToNow() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("383597");
        requestDTO.setHealthFacilityId(1297L);

        when(fhirServiceApiInterface.updatePrescribedFacility(any(), any(), any(RequestDTO.class)))
                .thenReturn(Boolean.TRUE);

        Date beforeCall = new Date();
        medicalReviewService.updatePrescribedFacility(requestDTO);
        Date afterCall = new Date();

        ArgumentCaptor<RequestDTO> requestCaptor = ArgumentCaptor.forClass(RequestDTO.class);
        verify(fhirServiceApiInterface).updatePrescribedFacility(any(), any(), requestCaptor.capture());
        Date capturedModifiedDate = requestCaptor.getValue().getProvenance().getModifiedDate();
        assertFalse(capturedModifiedDate.before(beforeCall));
        assertFalse(capturedModifiedDate.after(afterCall));
    }

    @Test
    void testUpdatePrescribedFacility_WithProvenanceButNullModifiedDate_DefaultsModifiedDateToNow() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("383597");
        requestDTO.setHealthFacilityId(1297L);
        requestDTO.setProvenance(new ProvenanceDTO());

        when(fhirServiceApiInterface.updatePrescribedFacility(any(), any(), any(RequestDTO.class)))
                .thenReturn(Boolean.TRUE);

        Date beforeCall = new Date();
        medicalReviewService.updatePrescribedFacility(requestDTO);
        Date afterCall = new Date();

        ArgumentCaptor<RequestDTO> requestCaptor = ArgumentCaptor.forClass(RequestDTO.class);
        verify(fhirServiceApiInterface).updatePrescribedFacility(any(), any(), requestCaptor.capture());
        Date capturedModifiedDate = requestCaptor.getValue().getProvenance().getModifiedDate();
        assertFalse(capturedModifiedDate.before(beforeCall));
        assertFalse(capturedModifiedDate.after(afterCall));
    }

    @Test
    void testUpdatePrescribedFacility_NullMemberId_ThrowsException() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setHealthFacilityId(1297L);

        assertThrows(DataNotAcceptableException.class, () -> medicalReviewService.updatePrescribedFacility(requestDTO));
    }

    @Test
    void testUpdatePrescribedFacility_NullHealthFacilityId_ThrowsException() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("383597");

        assertThrows(DataNotAcceptableException.class, () -> medicalReviewService.updatePrescribedFacility(requestDTO));
    }
}

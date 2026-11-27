package com.mdtlabs.coreplatform.spiceservice.telesupport.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportPatientRecordDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.ChiefdomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeleSupportServiceImplTest {

    private static final Long PATIENT_TRACK_ID = 1285L;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private PrescriptionService prescriptionService;

    @InjectMocks
    private TeleSupportServiceImpl teleSupportService;

    @Test
    void getPatientRecord_nullPatientTrackId_throwsBadRequest() {
        Assertions.assertThrows(BadRequestException.class, () -> teleSupportService.getPatientRecord(null, null, null));
    }

    @Test
    void getPatientRecord_aggregatesBioClinicalAndCallData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("1285");
            member.setName("AFRUZA AKHTER");
            member.setPhoneNumber("1916959328");
            member.setGender("female");
            member.setPatientReference("Patient/abc");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("AFRUZA");
            patientDetails.setLastName("AKHTER");
            patientDetails.setBmi(25.57);
            patientDetails.setReferredReasons(List.of("BG"));
            patientDetails.setPatientReference("Patient/abc");

            AssessmentHistoryItemDTO screening = new AssessmentHistoryItemDTO();
            screening.setServiceProvided("SCREENED");
            screening.setVisitDate(new Date(System.currentTimeMillis() - 86_400_000L));
            screening.setServiceProvidedByName("CHCP CC");
            screening.setServiceProvidedByRole("COMMUNITY_HEALTH_CARE_PROVIDER");
            screening.setObservations(Map.of("bp", "90/70", "bg", "8.0 mmol/L", "bgType", "rbs"));

            AssessmentHistoryItemDTO medicalReview = new AssessmentHistoryItemDTO();
            medicalReview.setServiceProvided("ncdmedicalreview");
            medicalReview.setVisitDate(new Date());
            medicalReview.setServiceProvidedByName("CHCP CC");
            medicalReview.setServiceProvidedByRole("COMMUNITY_HEALTH_CARE_PROVIDER");
            medicalReview.setObservations(Map.of("bp", "120/80", "bg", "6.0 mmol/L"));
            medicalReview.setEncounterId("encounter-1");

            PrescriptionDTO prescription = new PrescriptionDTO();
            prescription.setEncounterId("encounter-1");
            prescription.setMedicationName("Metformin");

            FollowUpDetailDTO callDetail = new FollowUpDetailDTO();
            callDetail.setCallDate(new Date());
            callDetail.setStatus(CallStatus.SUCCESSFUL);
            callDetail.setCalledByUserFullName("Nurse Rahman");
            callDetail.setCalledByUserRole("NURSE");
            callDetail.setDuration(3.5);
            callDetail.setIsWillingToVisitUHC(true);

            FollowUpDTO followUp = new FollowUpDTO();
            followUp.setType(AppointmentType.NON_COMMUNITY_MEDICAL_REVIEW);
            followUp.setFollowUpDetails(List.of(callDetail));

            HealthFacility healthFacility = new HealthFacility();
            healthFacility.setName("Aditmari UHC");
            Chiefdom chiefdom = new Chiefdom();
            chiefdom.setName("ADITMARI");
            healthFacility.setChiefdom(chiefdom);

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(screening, medicalReview));
            when(followUpService.getFollowUpsByMemberId("1285")).thenReturn(List.of(followUp));
            when(prescriptionService.getPrescriptions(any())).thenReturn(List.of(prescription));
            when(adminServiceApiInterface.getHealthFacilitiy(anyString(), any(), any())).thenReturn(healthFacility);

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(PATIENT_TRACK_ID, Constants.OVERDUE, null);

            ArgumentCaptor<PatientDTO> patientCaptor = ArgumentCaptor.forClass(PatientDTO.class);
            verify(fhirServiceApiInterface).searchPatientDetails(anyString(), anyString(), patientCaptor.capture());
            Assertions.assertEquals("1285", patientCaptor.getValue().getId());
            Assertions.assertEquals(Constants.ASSESSMENT, patientCaptor.getValue().getType());
            Assertions.assertEquals(Boolean.TRUE, patientCaptor.getValue().getScopeToCurrentUser());

            Assertions.assertNotNull(patientRecord.getBioData());
            Assertions.assertEquals("AFRUZA", patientRecord.getBioData().getFirstName());
            Assertions.assertEquals("AKHTER", patientRecord.getBioData().getLastName());
            Assertions.assertEquals("AFRUZA AKHTER", patientRecord.getBioData().getFullName());
            Assertions.assertEquals("BG", patientRecord.getBioData().getReferredReason());
            Assertions.assertEquals("ADITMARI", patientRecord.getBioData().getUpazilaName());
            Assertions.assertEquals(Integer.valueOf(90), patientRecord.getBioData().getLatestScreeningAvgSystolic());
            Assertions.assertEquals(2, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals("120/80 mmHg", patientRecord.getLastTenClinicalInformation().get(0).getBloodPressure());
            Assertions.assertEquals(List.of("Metformin"), patientRecord.getLastTenClinicalInformation().get(0).getMedications());
            Assertions.assertEquals("90/70 mmHg", patientRecord.getLastTenClinicalInformation().get(1).getBloodPressure());
            Assertions.assertEquals(1, patientRecord.getLastTenCallInformation().size());
            Assertions.assertEquals("Nurse Rahman", patientRecord.getLastTenCallInformation().get(0).getCalledBy());
            Assertions.assertEquals("NURSE", patientRecord.getLastTenCallInformation().get(0).getCalledByRole());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    // ---- TeleCounsellor: patient record scoped to the payload Upazila's district partition ----

    @Test
    void getPatientRecord_telecounselorWithoutUpazila_fallsBackToCrossPartitionSearch() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_TECHNICAL_TELECOUNSELOR);
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("145");
            member.setName("Screened Patient");
            List<Long> upazilaSeen = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        upazilaSeen.add(com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.get());
                        return member;
                    });
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        upazilaSeen.add(com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.get());
                        return List.of();
                    });
            when(followUpService.getFollowUpsByMemberId("145")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(145L, Constants.OVERDUE, null);

            // Backward compatibility: record is still served, and no Upazila (so no X-Upazila-Id header) is
            // attached to any fhir-mapper call -> legacy _ALL search.
            Assertions.assertNotNull(patientRecord);
            Assertions.assertFalse(upazilaSeen.isEmpty());
            Assertions.assertTrue(upazilaSeen.stream().allMatch(java.util.Objects::isNull), upazilaSeen.toString());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_telecounselorWithUpazila_everyFhirCallIncludingAsyncCarriesIt() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR);
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("145");
            member.setName("Screened Patient");
            List<Long> upazilaSeen = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        upazilaSeen.add(com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.get());
                        return member;
                    });
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        upazilaSeen.add(com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.get());
                        return null;
                    });
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        upazilaSeen.add(com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.get());
                        return List.of();
                    });
            when(followUpService.getFollowUpsByMemberId("145")).thenReturn(List.of());

            teleSupportService.getPatientRecord(145L, Constants.SCREENED, 4L);

            // main-thread member lookup + async search details + async assessment history
            Assertions.assertTrue(upazilaSeen.size() >= 3, upazilaSeen.toString());
            Assertions.assertTrue(upazilaSeen.stream().allMatch(id -> Long.valueOf(4L).equals(id)), upazilaSeen.toString());
            Assertions.assertNull(com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.get());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_searchPatientDetailsFails_fallsBackToMemberBio() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("145");
            member.setName("Screened Patient");
            member.setPhoneNumber("01942418926");
            member.setGender("female");
            member.setSubVillage("DURGAPUR");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenThrow(new RuntimeException("ncd-patientDetails failed"));
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("145")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(145L, Constants.SCREENED, null);

            Assertions.assertNotNull(patientRecord.getBioData());
            Assertions.assertEquals("Screened", patientRecord.getBioData().getFirstName());
            Assertions.assertEquals("Patient", patientRecord.getBioData().getLastName());
            Assertions.assertEquals("Screened Patient", patientRecord.getBioData().getFullName());
            Assertions.assertEquals("Female", patientRecord.getBioData().getGender());
            Assertions.assertEquals("01942418926", patientRecord.getBioData().getMobileNumber());
            Assertions.assertEquals("DURGAPUR", patientRecord.getBioData().getVillageName());
            Assertions.assertNull(patientRecord.getBioData().getLastVisitDate());
            Assertions.assertTrue(patientRecord.getLastTenClinicalInformation().isEmpty());
            Assertions.assertTrue(patientRecord.getLastTenCallInformation().isEmpty());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_enrichesBmiAndCvdRiskFromAssessmentHistoryWhenPatientDetailsOmitThem() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("102");
            member.setName("Suhani");
            member.setPhoneNumber("01942718926");
            member.setGender("female");
            member.setVillage("DURGAPUR");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Suhani");
            patientDetails.setGender("female");
            patientDetails.setPhoneNumber("01942718926");
            // ncd-patientDetails often omits community standalone BMI / CVD vitals.

            AssessmentHistoryItemDTO communityVisit = new AssessmentHistoryItemDTO();
            communityVisit.setServiceProvided("ncdmedicalreview");
            communityVisit.setVisitDate(new Date());
            communityVisit.setObservations(Map.of(
                    "bp", "190/95",
                    "bg", "25",
                    "bmi", "24.22",
                    "height", "155",
                    "weight", "58",
                    "cvdRiskScore", "22",
                    "cvdRiskLevel", "High risk"));

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(communityVisit));
            when(followUpService.getFollowUpsByMemberId("102")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(102L, Constants.OVERDUE, null);

            Assertions.assertEquals(24.22, patientRecord.getBioData().getBmi());
            Assertions.assertEquals(155.0, patientRecord.getBioData().getHeight());
            Assertions.assertEquals(58.0, patientRecord.getBioData().getWeight());
            Assertions.assertEquals("22%", patientRecord.getBioData().getCvdRisk());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_computesBmiFromHeightAndWeightWhenBmiMissing() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("103");
            member.setName("Compute BMI");
            member.setGender("female");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Compute");
            patientDetails.setHeight(160.0);
            patientDetails.setWeight(64.0);

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("103")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(103L, Constants.OVERDUE, null);

            Assertions.assertEquals(25.0, patientRecord.getBioData().getBmi());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_excludesMedicalReviewVisitShellFromClinicalHistory() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("104");
            member.setName("Suhani");
            member.setGender("female");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Suhani");

            AssessmentHistoryItemDTO visitShell = new AssessmentHistoryItemDTO();
            visitShell.setServiceProvided("medicalreviewvisit");
            visitShell.setVisitDate(new Date(System.currentTimeMillis() - 86_400_000L));
            visitShell.setServiceProvidedByName("Sonia Sk");
            visitShell.setServiceProvidedByRole("Shastiya Kormi");
            visitShell.setEncounterId("visit-shell-1");

            AssessmentHistoryItemDTO medicalReview = new AssessmentHistoryItemDTO();
            medicalReview.setServiceProvided("ncdmedicalreview");
            medicalReview.setVisitDate(new Date());
            medicalReview.setFacilityName("Test HF");
            medicalReview.setServiceProvidedByName("Sonia Nurse");
            medicalReview.setServiceProvidedByRole("Nurse");
            medicalReview.setObservations(Map.of("bp", "190/95", "bg", "25"));
            medicalReview.setEncounterId("ncd-review-1");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(visitShell, medicalReview));
            when(followUpService.getFollowUpsByMemberId("104")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(104L, Constants.OVERDUE, null);

            Assertions.assertEquals(1, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals("Sonia Nurse",
                    patientRecord.getLastTenClinicalInformation().get(0).getPerformedBy());
            Assertions.assertEquals("190/95 mmHg",
                    patientRecord.getLastTenClinicalInformation().get(0).getBloodPressure());
            Assertions.assertEquals("Test HF",
                    patientRecord.getLastTenClinicalInformation().get(0).getVisitPlace());
            Assertions.assertEquals(medicalReview.getVisitDate(),
                    patientRecord.getBioData().getLastVisitDate());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_prefersNewerAssessmentHistoryVisitDateOverStaleLastReviewDate() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("107");
            member.setName("Rina");
            member.setGender("female");

            Date staleFirstFollowUp = Date.from(Instant.now().minus(90, ChronoUnit.DAYS));
            Date latestFollowUp = Date.from(Instant.now().minus(70, ChronoUnit.DAYS));

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Rina");
            patientDetails.setGender("female");
            patientDetails.setLastReviewDate(staleFirstFollowUp);

            AssessmentHistoryItemDTO firstReview = new AssessmentHistoryItemDTO();
            firstReview.setServiceProvided("ncdmedicalreview");
            firstReview.setVisitDate(staleFirstFollowUp);
            firstReview.setObservations(Map.of("bp", "140/90"));
            firstReview.setEncounterId("ncd-old");

            AssessmentHistoryItemDTO secondReview = new AssessmentHistoryItemDTO();
            secondReview.setServiceProvided("ncdmedicalreview");
            secondReview.setVisitDate(latestFollowUp);
            secondReview.setObservations(Map.of("bp", "130/85"));
            secondReview.setEncounterId("ncd-new");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(firstReview, secondReview));
            when(followUpService.getFollowUpsByMemberId("107")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(107L, Constants.MISSED_VISIT, null);

            Assertions.assertEquals(latestFollowUp, patientRecord.getBioData().getLastVisitDate());
            Assertions.assertEquals(2, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals(latestFollowUp,
                    patientRecord.getLastTenClinicalInformation().get(0).getVisitDate());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_enrichesDiagnosisLastVisitAndUnionWhenSearchDetailsOmitThem() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("106");
            member.setName("Aftab");
            member.setGender("female");
            member.setSubVillageId(99L);
            member.setVillageId("42");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Aftab");
            patientDetails.setGender("female");
            patientDetails.setPatientReference("Patient/xyz");
            ConfirmDiagnosisDTO confirmDiagnosis = new ConfirmDiagnosisDTO();
            confirmDiagnosis.setDiagnosis(List.of(Map.of(Constants.NAME, "Hypertension", Constants.VALUE, "htn")));
            patientDetails.setConfirmDiagnosis(confirmDiagnosis);

            Date lastVisit = new Date();
            AssessmentHistoryItemDTO medicalReview = new AssessmentHistoryItemDTO();
            medicalReview.setServiceProvided("ncdmedicalreview");
            medicalReview.setVisitDate(lastVisit);
            medicalReview.setObservations(Map.of("bp", "190/95", "bg", "25"));

            VillageDTO village = new VillageDTO();
            village.setId(42L);
            village.setName("DURGAPUR");
            village.setChiefdomId(7L);
            village.setCountryId(1L);

            ChiefdomDTO upazila = new ChiefdomDTO();
            upazila.setName("ADITMARI");

            SubVillageDTO subVillage = new SubVillageDTO();
            subVillage.setId(99L);
            subVillage.setName("DAKADUKA-00");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(medicalReview));
            when(followUpService.getFollowUpsByMemberId("106")).thenReturn(List.of());
            when(adminServiceApiInterface.getVillageByIds(anyString(), anyString(), any()))
                    .thenReturn(List.of(village));
            when(adminServiceApiInterface.getChiefdomsByIds(anyString(), any(), any(), any()))
                    .thenReturn(List.of(upazila));
            when(adminServiceApiInterface.getSubVillagesByVillageIds(anyString(), anyString(), any()))
                    .thenReturn(Map.of(42L, List.of(subVillage)));

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(106L, Constants.OVERDUE, null);

            Assertions.assertEquals("Hypertension", patientRecord.getBioData().getDiagnosis());
            Assertions.assertEquals(List.of("Hypertension"),
                    patientRecord.getBioData().getPatientConfirmDiagnosis());
            Assertions.assertEquals(lastVisit, patientRecord.getBioData().getLastVisitDate());
            Assertions.assertEquals("DAKADUKA-00", patientRecord.getBioData().getVillageName());
            Assertions.assertEquals("DURGAPUR", patientRecord.getBioData().getUnionName());
            Assertions.assertEquals("ADITMARI", patientRecord.getBioData().getUpazilaName());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_mapsFlatPatientConfirmDiagnosisList() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("107");
            member.setName("Hasan Zalil");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Hasan Zalil");
            patientDetails.setPatientReference("833858");
            patientDetails.setPatientConfirmDiagnosis(List.of("dmType2", "Hypertension"));

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("107")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(107L, Constants.OVERDUE, null);

            Assertions.assertEquals("Hasan", patientRecord.getBioData().getFirstName());
            Assertions.assertEquals("Zalil", patientRecord.getBioData().getLastName());
            Assertions.assertEquals("Hasan Zalil", patientRecord.getBioData().getFullName());
            Assertions.assertEquals("dmType2, Hypertension", patientRecord.getBioData().getDiagnosis());
            Assertions.assertEquals(List.of("dmType2", "Hypertension"),
                    patientRecord.getBioData().getPatientConfirmDiagnosis());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_mergesConfirmDiagnosisAndVitalsFromGetPatientDetails() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("830");
            member.setName("Aftab");
            member.setGender("female");
            member.setPatientId("832");
            member.setPhoneNumber("01982338023");
            member.setVillageId("5");
            member.setSubVillageId(14L);

            // searchPatientDetails omits status-condition diagnosis and bio metrics.
            PatientDetailsDTO searchDetails = new PatientDetailsDTO();
            searchDetails.setFirstName("Aftab");
            searchDetails.setGender("female");
            searchDetails.setPhoneNumber("01982338023");
            searchDetails.setEnrollmentAt("2026-07-19T22:53:54");
            searchDetails.setPatientReference("832");

            PatientDetailsDTO enrolledDetails = new PatientDetailsDTO();
            enrolledDetails.setId("832");
            enrolledDetails.setPatientReference("832");
            enrolledDetails.setPatientConfirmDiagnosis(List.of("Hypertension"));
            enrolledDetails.setHeight(155.0);
            enrolledDetails.setWeight(55.0);
            enrolledDetails.setBmi(22.22);

            VillageDTO village = new VillageDTO();
            village.setId(5L);
            village.setName("DURGAPUR");
            village.setChiefdomId(7L);
            village.setCountryId(1L);
            ChiefdomDTO upazila = new ChiefdomDTO();
            upazila.setName("ADITMARI");
            SubVillageDTO subVillage = new SubVillageDTO();
            subVillage.setId(14L);
            subVillage.setName("DAKADUKA-00");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(searchDetails);
            when(fhirServiceApiInterface.getPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(enrolledDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("830")).thenReturn(List.of());
            when(adminServiceApiInterface.getVillageByIds(anyString(), anyString(), any()))
                    .thenReturn(List.of(village));
            when(adminServiceApiInterface.getChiefdomsByIds(anyString(), any(), any(), any()))
                    .thenReturn(List.of(upazila));
            when(adminServiceApiInterface.getSubVillagesByVillageIds(anyString(), anyString(), any()))
                    .thenReturn(Map.of(5L, List.of(subVillage)));

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(830L, Constants.OVERDUE, null);

            Assertions.assertEquals("Hypertension", patientRecord.getBioData().getDiagnosis());
            Assertions.assertEquals(List.of("Hypertension"),
                    patientRecord.getBioData().getPatientConfirmDiagnosis());
            Assertions.assertEquals(155.0, patientRecord.getBioData().getHeight());
            Assertions.assertEquals(55.0, patientRecord.getBioData().getWeight());
            Assertions.assertEquals(22.22, patientRecord.getBioData().getBmi());

            ArgumentCaptor<PatientDTO> patientCaptor = ArgumentCaptor.forClass(PatientDTO.class);
            verify(fhirServiceApiInterface).getPatientDetails(anyString(), anyString(), patientCaptor.capture());
            Assertions.assertEquals("832", patientCaptor.getValue().getPatientId());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_prefersSubVillageIdOverCorruptAddressCity() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("830");
            member.setName("Aftab");
            member.setGender("female");
            // Address.city wrongly stores upazila for some enrolled members.
            member.setSubVillage("ADITMARI");
            member.setSubVillageId(99L);
            member.setVillageId("42");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Aftab");
            patientDetails.setPatientReference("Patient/xyz");

            VillageDTO village = new VillageDTO();
            village.setId(42L);
            village.setName("DURGAPUR");
            village.setChiefdomId(7L);
            village.setCountryId(1L);
            ChiefdomDTO upazila = new ChiefdomDTO();
            upazila.setName("ADITMARI");
            SubVillageDTO subVillage = new SubVillageDTO();
            subVillage.setId(99L);
            subVillage.setName("DAKADUKA-00");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("830")).thenReturn(List.of());
            when(adminServiceApiInterface.getVillageByIds(anyString(), anyString(), any()))
                    .thenReturn(List.of(village));
            when(adminServiceApiInterface.getChiefdomsByIds(anyString(), any(), any(), any()))
                    .thenReturn(List.of(upazila));
            when(adminServiceApiInterface.getSubVillagesByVillageIds(anyString(), anyString(), any()))
                    .thenReturn(Map.of(42L, List.of(subVillage)));

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(830L, Constants.OVERDUE, null);

            Assertions.assertEquals("DAKADUKA-00", patientRecord.getBioData().getVillageName());
            Assertions.assertEquals("DURGAPUR", patientRecord.getBioData().getUnionName());
            Assertions.assertEquals("ADITMARI", patientRecord.getBioData().getUpazilaName());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_screenedType_omitsLastVisitDateEvenWhenHistoryExists() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("378");
            member.setName("Gagan Khan");
            member.setGender("male");
            member.setSubVillage("DAKADUKA-00");
            member.setVillageId("42");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Gagan");
            patientDetails.setLastName("Khan");

            AssessmentHistoryItemDTO screening = new AssessmentHistoryItemDTO();
            screening.setServiceProvided("SCREENED");
            screening.setVisitDate(new Date());
            screening.setObservations(Map.of("bp", "221/88", "bg", "25"));

            VillageDTO village = new VillageDTO();
            village.setId(42L);
            village.setName("DURGAPUR");
            village.setChiefdomId(7L);
            village.setCountryId(1L);
            ChiefdomDTO upazila = new ChiefdomDTO();
            upazila.setName("ADITMARI");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(screening));
            when(followUpService.getFollowUpsByMemberId("378")).thenReturn(List.of());
            when(adminServiceApiInterface.getVillageByIds(anyString(), anyString(), any()))
                    .thenReturn(List.of(village));
            when(adminServiceApiInterface.getChiefdomsByIds(anyString(), any(), any(), any()))
                    .thenReturn(List.of(upazila));

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(378L, Constants.SCREENED, null);

            Assertions.assertNull(patientRecord.getBioData().getLastVisitDate());
            Assertions.assertEquals("DAKADUKA-00", patientRecord.getBioData().getVillageName());
            Assertions.assertEquals("DURGAPUR", patientRecord.getBioData().getUnionName());
            Assertions.assertEquals("ADITMARI", patientRecord.getBioData().getUpazilaName());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_visitShellOnly_returnsEmptyClinicalHistory() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("105");
            member.setName("Shell Only");
            member.setGender("female");

            AssessmentHistoryItemDTO visitShell = new AssessmentHistoryItemDTO();
            visitShell.setServiceProvided("medicalreviewvisit");
            visitShell.setVisitDate(new Date());
            visitShell.setServiceProvidedByName("Sonia Sk");
            visitShell.setServiceProvidedByRole("Shastiya Kormi");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(null);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(visitShell));
            when(followUpService.getFollowUpsByMemberId("105")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(105L, Constants.SCREENED, null);

            Assertions.assertTrue(patientRecord.getLastTenClinicalInformation().isEmpty());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_missingLastName_returnsEmptyString() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("201");
            member.setName("AFRUZA");
            member.setGender("female");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("AFRUZA");
            patientDetails.setLastName(null);

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("201")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(201L, Constants.OVERDUE, null);

            Assertions.assertEquals("AFRUZA", patientRecord.getBioData().getFirstName());
            Assertions.assertEquals(Constants.EMPTY, patientRecord.getBioData().getLastName());
            Assertions.assertEquals("AFRUZA", patientRecord.getBioData().getFullName());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_mapsSymptomsReferralAndRoleCodeInClinicalHistory() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("200");
            member.setName("Salman Khan");
            member.setGender("male");

            AssessmentHistoryItemDTO uhcReferral = new AssessmentHistoryItemDTO();
            uhcReferral.setServiceProvided("NCD");
            uhcReferral.setVisitDate(new Date());
            uhcReferral.setPractitionerId("496426");
            uhcReferral.setObservations(Map.of("bp", "221/88", "bg", "25", "symptoms", "Headache, Dizziness"));
            uhcReferral.setReferralStatus("Referred");
            uhcReferral.setReferralFacilityType("Upazila Health Complex");

            AssessmentHistoryItemDTO ccReferral = new AssessmentHistoryItemDTO();
            ccReferral.setServiceProvided("NCD");
            ccReferral.setVisitDate(new Date(System.currentTimeMillis() - 86_400_000L));
            ccReferral.setPractitionerId("496426");
            ccReferral.setObservations(Map.of("bp", "142/87", "bg", "25"));
            ccReferral.setReferralStatus("Referred");
            ccReferral.setReferralFacilityType("Community Clinic");

            UserFhirSummaryDTO userSummary = new UserFhirSummaryDTO();
            userSummary.setFhirId("496426");
            userSummary.setFirstName("Mst. Halima");
            userSummary.setLastName("Khatun");
            userSummary.setRoleName("Shastiya Kormi");
            userSummary.setRoleCode("SHASTIYA_KORMI");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(null);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(uhcReferral, ccReferral));
            when(userServiceApiInterface.getUsersByFhirIds(anyString(), anyString(), any()))
                    .thenReturn(org.springframework.http.ResponseEntity.ok(List.of(userSummary)));
            when(followUpService.getFollowUpsByMemberId("200")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(200L, Constants.SCREENED, null);

            Assertions.assertEquals(2, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals(List.of("Headache", "Dizziness"),
                    patientRecord.getLastTenClinicalInformation().get(0).getSymptoms());
            Assertions.assertEquals(Boolean.FALSE,
                    patientRecord.getLastTenClinicalInformation().get(0).getReferredToCc());
            Assertions.assertEquals("SHASTIYA_KORMI",
                    patientRecord.getLastTenClinicalInformation().get(0).getPerformedByRole());
            Assertions.assertEquals(Boolean.TRUE,
                    patientRecord.getLastTenClinicalInformation().get(1).getReferredToCc());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_includesMedicalReviewsAndAssessmentsExcludingVisitShellAndEnrollment() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("843502");
            member.setName("Salman Khan");
            member.setGender("male");

            PatientDetailsDTO patientDetails = new PatientDetailsDTO();
            patientDetails.setFirstName("Salman");
            patientDetails.setLastName("Khan");

            AssessmentHistoryItemDTO medicalReview = historyItem("ncdmedicalreview", "843764",
                    new Date(1_754_118_640_000L), Map.of("bp", "130/95"), "Hatibandha UHC");
            AssessmentHistoryItemDTO enrollment = historyItem("enrollment", "843744",
                    new Date(1_754_118_388_000L), Map.of("confirmDiagnosis", "dmType2, Hypertension"),
                    "Hatibandha UHC");
            AssessmentHistoryItemDTO visitShell = historyItem("medicalreviewvisit", "843754",
                    new Date(1_754_114_634_000L), null, null);
            AssessmentHistoryItemDTO ncdRecent = historyItem("NCD", "843675",
                    new Date(1_754_108_734_000L), Map.of("bp", "142/87", "bg", "25"), null);
            AssessmentHistoryItemDTO ncdOlder = historyItem("NCD", "843642",
                    new Date(1_753_676_734_000L), Map.of("bp", "221/88", "bg", "25",
                            "symptoms", "palpitations, unableToSpeakSlurredSpeech"), null);

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(medicalReview, enrollment, visitShell, ncdRecent, ncdOlder));
            when(followUpService.getFollowUpsByMemberId("843502")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(843502L, Constants.OVERDUE, null);

            // enrollment (confirm-diagnosis from /patient/register) and visit shells are excluded
            Assertions.assertEquals(3, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals("130/95 mmHg",
                    patientRecord.getLastTenClinicalInformation().get(0).getBloodPressure());
            Assertions.assertEquals("Hatibandha UHC",
                    patientRecord.getLastTenClinicalInformation().get(0).getVisitPlace());
            Assertions.assertEquals("142/87 mmHg",
                    patientRecord.getLastTenClinicalInformation().get(1).getBloodPressure());
            Assertions.assertEquals(List.of("palpitations", "unableToSpeakSlurredSpeech"),
                    patientRecord.getLastTenClinicalInformation().get(2).getSymptoms());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_nurseVisitSameDateAsDownReferral_marksReferredToCcTrue() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("819281");
            member.setName("Nurse Visit Patient");
            member.setGender("female");

            Date visitDate = Date.from(Instant.parse("2026-08-05T05:41:20Z"));
            Date referralDate = Date.from(Instant.parse("2026-08-05T10:00:00Z"));

            AssessmentHistoryItemDTO nurseVisit = new AssessmentHistoryItemDTO();
            nurseVisit.setServiceProvided("ncdmedicalreview");
            nurseVisit.setVisitDate(visitDate);
            nurseVisit.setServiceProvidedByRole("NURSE");
            nurseVisit.setObservations(Map.of("bp", "120/80"));

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(null);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(nurseVisit));
            when(fhirServiceApiInterface.getPrescribedFacilityUpdateDates(anyString(), anyString(), any()))
                    .thenReturn(List.of(referralDate));
            when(followUpService.getFollowUpsByMemberId("819281")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(819281L, Constants.OVERDUE, null);

            Assertions.assertEquals(1, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals(Boolean.TRUE,
                    patientRecord.getLastTenClinicalInformation().get(0).getReferredToCc());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_nurseVisitDifferentDateFromDownReferral_marksReferredToCcFalse() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("819282");
            member.setName("Nurse Visit Patient Two");
            member.setGender("female");

            Date visitDate = Date.from(Instant.parse("2026-08-05T05:41:20Z"));
            // Referral authored the day after the visit — must not retroactively apply.
            Date referralDate = Date.from(Instant.parse("2026-08-06T10:00:00Z"));

            AssessmentHistoryItemDTO nurseVisit = new AssessmentHistoryItemDTO();
            nurseVisit.setServiceProvided("ncdmedicalreview");
            nurseVisit.setVisitDate(visitDate);
            nurseVisit.setServiceProvidedByRole("NURSE");
            nurseVisit.setObservations(Map.of("bp", "120/80"));

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(null);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(nurseVisit));
            when(fhirServiceApiInterface.getPrescribedFacilityUpdateDates(anyString(), anyString(), any()))
                    .thenReturn(List.of(referralDate));
            when(followUpService.getFollowUpsByMemberId("819282")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(819282L, Constants.OVERDUE, null);

            Assertions.assertEquals(1, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals(Boolean.FALSE,
                    patientRecord.getLastTenClinicalInformation().get(0).getReferredToCc());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_nonNurseRole_referredToCcUnaffectedByDownReferralOnSameDate() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("819283");
            member.setName("Community Worker Visit Patient");
            member.setGender("female");

            Date visitDate = Date.from(Instant.parse("2026-08-05T05:41:20Z"));
            Date referralDate = Date.from(Instant.parse("2026-08-05T09:00:00Z"));

            AssessmentHistoryItemDTO communityVisit = new AssessmentHistoryItemDTO();
            communityVisit.setServiceProvided("NCD");
            communityVisit.setVisitDate(visitDate);
            communityVisit.setServiceProvidedByRole("SHASTIYA_KORMI");
            communityVisit.setObservations(Map.of("bp", "120/80"));
            communityVisit.setReferralStatus("Referred");
            communityVisit.setReferralFacilityType("Upazila Health Complex");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(null);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(communityVisit));
            when(fhirServiceApiInterface.getPrescribedFacilityUpdateDates(anyString(), anyString(), any()))
                    .thenReturn(List.of(referralDate));
            when(followUpService.getFollowUpsByMemberId("819283")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(819283L, Constants.OVERDUE, null);

            // Non-NURSE records keep formatReferralStatus's static referralFacilityType-based value,
            // regardless of any same-date down-referral event.
            Assertions.assertEquals(Boolean.FALSE,
                    patientRecord.getLastTenClinicalInformation().get(0).getReferredToCc());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getPatientRecord_prescribedFacilityHistoryFetchFails_fallsBackWithoutBreakingClinicalHistory() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        try {
            HouseholdMemberDTO member = new HouseholdMemberDTO();
            member.setId("819284");
            member.setName("Fetch Failure Patient");
            member.setGender("female");

            AssessmentHistoryItemDTO nurseVisit = new AssessmentHistoryItemDTO();
            nurseVisit.setServiceProvided("ncdmedicalreview");
            nurseVisit.setVisitDate(Date.from(Instant.parse("2026-08-05T05:41:20Z")));
            nurseVisit.setServiceProvidedByRole("NURSE");
            nurseVisit.setObservations(Map.of("bp", "120/80"));

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(null);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(nurseVisit));
            when(fhirServiceApiInterface.getPrescribedFacilityUpdateDates(anyString(), anyString(), any()))
                    .thenThrow(new RuntimeException("fhir-mapper unavailable"));
            when(followUpService.getFollowUpsByMemberId("819284")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(819284L, Constants.OVERDUE, null);

            Assertions.assertEquals(1, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals(Boolean.FALSE,
                    patientRecord.getLastTenClinicalInformation().get(0).getReferredToCc());
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    private AssessmentHistoryItemDTO historyItem(String serviceProvided, String encounterId, Date visitDate,
            Map<String, String> observations, String facilityName) {
        AssessmentHistoryItemDTO item = new AssessmentHistoryItemDTO();
        item.setServiceProvided(serviceProvided);
        item.setEncounterId(encounterId);
        item.setVisitDate(visitDate);
        item.setObservations(observations);
        item.setFacilityName(facilityName);
        item.setServiceProvidedByName("Mst. Halima Khatun");
        item.setServiceProvidedByRole("SHASTIYA_KORMI");
        return item;
    }
}

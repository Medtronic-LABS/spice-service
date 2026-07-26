package com.mdtlabs.coreplatform.spiceservice.telesupport.service.impl;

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
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportPatientRecordDTO;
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
        Assertions.assertThrows(BadRequestException.class, () -> teleSupportService.getPatientRecord(null));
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
            screening.setVisitDate(new Date());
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

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenReturn(patientDetails);
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of(screening, medicalReview));
            when(followUpService.getFollowUpsByMemberId("1285")).thenReturn(List.of(followUp));
            when(prescriptionService.getPrescriptions(any())).thenReturn(List.of(prescription));
            when(adminServiceApiInterface.getHealthFacilitiy(anyString(), any(), any())).thenReturn(healthFacility);

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(PATIENT_TRACK_ID);

            ArgumentCaptor<PatientDTO> patientCaptor = ArgumentCaptor.forClass(PatientDTO.class);
            verify(fhirServiceApiInterface).searchPatientDetails(anyString(), anyString(), patientCaptor.capture());
            Assertions.assertEquals("1285", patientCaptor.getValue().getId());
            Assertions.assertEquals(Constants.ASSESSMENT, patientCaptor.getValue().getType());

            Assertions.assertNotNull(patientRecord.getBioData());
            Assertions.assertEquals("AFRUZA", patientRecord.getBioData().getFirstName());
            Assertions.assertEquals("BG", patientRecord.getBioData().getReferredReason());
            Assertions.assertEquals("Aditmari UHC", patientRecord.getBioData().getUpazilaName());
            Assertions.assertEquals(Integer.valueOf(90), patientRecord.getBioData().getLatestScreeningAvgSystolic());
            Assertions.assertEquals(1, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals("120/80 mmHg", patientRecord.getLastTenClinicalInformation().get(0).getBloodPressure());
            Assertions.assertEquals(List.of("Metformin"), patientRecord.getLastTenClinicalInformation().get(0).getMedications());
            Assertions.assertEquals(1, patientRecord.getLastTenCallInformation().size());
            Assertions.assertEquals("Nurse Rahman", patientRecord.getLastTenCallInformation().get(0).getCalledBy());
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
            member.setVillage("DURGAPUR");

            when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any()))
                    .thenReturn(member);
            when(fhirServiceApiInterface.searchPatientDetails(anyString(), anyString(), any()))
                    .thenThrow(new RuntimeException("ncd-patientDetails failed"));
            when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any()))
                    .thenReturn(List.of());
            when(followUpService.getFollowUpsByMemberId("145")).thenReturn(List.of());

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(145L);

            Assertions.assertNotNull(patientRecord.getBioData());
            Assertions.assertEquals("Screened", patientRecord.getBioData().getFirstName());
            Assertions.assertEquals("Patient", patientRecord.getBioData().getLastName());
            Assertions.assertEquals("Female", patientRecord.getBioData().getGender());
            Assertions.assertEquals("01942418926", patientRecord.getBioData().getMobileNumber());
            Assertions.assertEquals("DURGAPUR", patientRecord.getBioData().getVillageName());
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

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(102L);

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

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(103L);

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

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(104L);

            Assertions.assertEquals(1, patientRecord.getLastTenClinicalInformation().size());
            Assertions.assertEquals("Sonia Nurse",
                    patientRecord.getLastTenClinicalInformation().get(0).getPerformedBy());
            Assertions.assertEquals("190/95 mmHg",
                    patientRecord.getLastTenClinicalInformation().get(0).getBloodPressure());
            Assertions.assertEquals("Test HF",
                    patientRecord.getLastTenClinicalInformation().get(0).getVisitPlace());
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

            TeleSupportPatientRecordDTO patientRecord = teleSupportService.getPatientRecord(105L);

            Assertions.assertTrue(patientRecord.getLastTenClinicalInformation().isEmpty());
        } finally {
            TestDataProvider.cleanUp();
        }
    }
}

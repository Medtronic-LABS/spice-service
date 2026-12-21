package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import feign.FeignException;
import feign.RetryableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.CfrServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CfrServiceResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.DashboardKpi;
import com.mdtlabs.coreplatform.spiceservice.patient.service.CommunityChiefdomVillageResolver;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScope;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tele Support KPIs on {@code /screening/dashboard-count} (UHIS-3838). The other dashboard behaviour is covered by
 * {@code ScreeningServiceTest}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceImplTest {

    private static final String TOKEN = "BearerTest";

    private static final String CLIENT = "mob";

    private static final Long TENANT_ID = 1L;

    /** Index of the first Tele Support KPI: the five dashboard counts come first. */
    private static final int TELE_SUPPORT_START = DashboardKpi.TOTAL_CALLS.ordinal();

    @InjectMocks
    private ScreeningServiceImpl screeningService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private CfrServiceApiInterface cfrServiceApiInterface;

    @Mock
    private CommunityChiefdomVillageResolver communityChiefdomVillageResolver;

    private DashboardDetails fhirCounts;

    @BeforeEach
    void setUp() {
        TestDataProvider.init();
        fhirCounts = new DashboardDetails();
        fhirCounts.setScreened(9);
        fhirCounts.setAssessed(2);
        fhirCounts.setRegistered(3);
        fhirCounts.setReferred(5);
        fhirCounts.setDispensed(6);
        fhirCounts.setInvestigated(7);
        fhirCounts.setNutritionistLifestyleCount(8);
        fhirCounts.setPsychologicalNotesCount(10);
        fhirCounts.setMedicalReview(4);
        fhirCounts.setHypertensionOnly(11L);
        fhirCounts.setDiabetesOnly(12L);
        fhirCounts.setHypertensionAndDiabetes(13L);
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(fhirCounts);
        when(communityChiefdomVillageResolver.resolveVillageScope(any())).thenReturn(VillageScope.resolved(List.of(1L)));
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @Test
    void teleCounsellorGetsTheDashboardCountsThenTheTeleSupportKpisWithLabelsInOrder() {
        TestDataProvider.getStaticMock(Constants.ROLE_TECHNICAL_TELECOUNSELOR);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(teleCounts()));

        DashboardDetails result = screeningService.getPatientCountOfUsers(request());

        List<DashboardKpiDTO> kpis = result.getKpis();
        Assertions.assertEquals(List.of("medical_review", "registered", "hypertension_only", "diabetes_only",
                "hypertension_and_diabetes", "total_calls", "successful_calls", "unsuccessful_calls",
                "agreed_to_visit_uhc", "not_agreed_to_visit_uhc", "current_tele_l2c", "total_tele_l2c",
                "average_call_duration", "average_calls_per_day"), kpis.stream().map(DashboardKpiDTO::getKey).toList());
        Assertions.assertEquals(List.of("4", "3", "11", "12", "13",
                        "120", "90", "30", "60", "25", "18", "31", "03:24", "7.50"),
                kpis.stream().map(DashboardKpiDTO::getValue).toList());
        Assertions.assertEquals(new DashboardKpiDTO("medical_review", "Follow-up", "ফলো-আপ", "4"), kpis.get(0));
        Assertions.assertEquals(new DashboardKpiDTO("registered", "Registered", "নিবন্ধিত", "3"), kpis.get(1));
        Assertions.assertEquals(new DashboardKpiDTO("total_calls", "Total Calls", "মোট কল", "120"), kpis.get(5));
        Assertions.assertTrue(kpis.stream().map(DashboardKpiDTO::getKey).noneMatch(key -> List.of("screened",
                "assessed", "referred", "dispensed", "investigated", "nutritionist_lifestyle", "psychological_notes")
                .contains(key)));
        // The top-level fields keep their old format.
        Assertions.assertEquals(9, result.getScreened());
        Assertions.assertEquals(4, result.getMedicalReview());
        Assertions.assertEquals(11L, result.getHypertensionOnly());
    }

    @Test
    void nurseDiagnosisCountsThatCannotBeResolvedAreNullInKpisToo() {
        TestDataProvider.getStaticMock(Constants.ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(any())).thenReturn(VillageScope.unresolved());
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(teleCounts()));

        DashboardDetails result = screeningService.getPatientCountOfUsers(request());

        Assertions.assertNull(result.getHypertensionOnly());
        Map<String, String> values = new HashMap<>();
        result.getKpis().forEach(kpi -> values.put(kpi.getKey(), kpi.getValue()));
        Assertions.assertNull(values.get("hypertension_only"));
        Assertions.assertNull(values.get("diabetes_only"));
        Assertions.assertNull(values.get("hypertension_and_diabetes"));
        Assertions.assertEquals("4", values.get("medical_review"));
        Assertions.assertTrue(values.containsKey("hypertension_only"));
    }

    @Test
    void cfrIsAskedForTheCalendarDaysAsSentWithTheCallersHeaders() {
        TestDataProvider.getStaticMock(Constants.ROLE_NURSE);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(teleCounts()));

        screeningService.getPatientCountOfUsers(request());

        ArgumentCaptor<TeleSupportDashboardRequestDTO> period = ArgumentCaptor.forClass(TeleSupportDashboardRequestDTO.class);
        verify(cfrServiceApiInterface).getTeleSupportDashboardCount(eq(TOKEN), eq(CLIENT), eq(TENANT_ID),
                period.capture());
        // 23:59:49Z on the 19th is still the 19th: the app stamps the local calendar day as UTC.
        Assertions.assertEquals(new TeleSupportDashboardRequestDTO("2026-11-01", "2026-11-19"), period.getValue());
    }

    @Test
    void averageCallsPerDayKeepsItsTwoDecimalsAndIsNeverInScientificNotation() {
        TestDataProvider.getStaticMock(Constants.ROLE_NURSE);
        TeleSupportDashboardCountDTO counts = teleCounts();
        counts.setAverageCallsPerDay(new BigDecimal("1E+1"));
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(counts));

        List<DashboardKpiDTO> kpis = screeningService.getPatientCountOfUsers(request()).getKpis();

        Assertions.assertEquals("10", kpis.get(kpis.size() - 1).getValue());
    }

    @Test
    void zeroCountsAreTheStringZeroNotNull() {
        TestDataProvider.getStaticMock(Constants.ROLE_NURSE);
        TeleSupportDashboardCountDTO counts = new TeleSupportDashboardCountDTO();
        counts.setAverageCallDuration("00:00");
        counts.setAverageCallsPerDay(new BigDecimal("0.00"));
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(counts));

        List<DashboardKpiDTO> kpis = screeningService.getPatientCountOfUsers(request()).getKpis();

        Assertions.assertEquals(List.of("0", "0", "0", "0", "0", "0", "0", "00:00", "0.00"),
                kpis.subList(TELE_SUPPORT_START, kpis.size()).stream().map(DashboardKpiDTO::getValue).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {Constants.ROLE_NURSE, Constants.ROLE_HE, Constants.ROLE_CHCP, Constants.ROLE_SHASTIYA_KORMI,
            Constants.ROLE_TECHNICAL_TELECOUNSELOR, Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR})
    void everyTeleSupportRoleGetsTheKpis(String role) {
        TestDataProvider.getStaticMock(role);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(teleCounts()));

        DashboardDetails result = screeningService.getPatientCountOfUsers(request());

        Assertions.assertEquals(DashboardKpi.values().length, result.getKpis().size());
    }

    @Test
    void otherRolesGetNoKpisAndCfrIsNotCalled() {
        TestDataProvider.getStaticMock(Constants.ROLE_HEALTH_FACILITY_ADMIN);

        DashboardDetails result = screeningService.getPatientCountOfUsers(request());

        Assertions.assertNull(result.getKpis());
        verify(cfrServiceApiInterface, never()).getTeleSupportDashboardCount(any(), any(), any(), any());
    }

    @Test
    void cfrFailureKeepsTheDashboardAndReturnsTheTeleSupportValuesAsNull() {
        TestDataProvider.getStaticMock(Constants.ROLE_HE);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenThrow(FeignException.class);

        DashboardDetails result = screeningService.getPatientCountOfUsers(request());

        assertTeleSupportValuesAreNull(result);
        Assertions.assertEquals(9, result.getScreened());
    }

    @Test
    void cfrTimeoutKeepsTheDashboardAndReturnsTheTeleSupportValuesAsNull() {
        TestDataProvider.getStaticMock(Constants.ROLE_TECHNICAL_TELECOUNSELOR);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenThrow(RetryableException.class);

        DashboardDetails result = screeningService.getPatientCountOfUsers(request());

        assertTeleSupportValuesAreNull(result);
        Assertions.assertEquals(9, result.getScreened());
    }

    @Test
    void cfrResponseWithoutAnEntityReturnsTheTeleSupportValuesAsNull() {
        TestDataProvider.getStaticMock(Constants.ROLE_CHCP);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any()))
                .thenReturn(envelope(null));

        assertTeleSupportValuesAreNull(screeningService.getPatientCountOfUsers(request()));
    }

    @Test
    void cfrReturningNothingReturnsTheTeleSupportValuesAsNull() {
        TestDataProvider.getStaticMock(Constants.ROLE_CHCP);
        when(cfrServiceApiInterface.getTeleSupportDashboardCount(any(), any(), any(), any())).thenReturn(null);

        assertTeleSupportValuesAreNull(screeningService.getPatientCountOfUsers(request()));
    }

    @Test
    void requestWithoutCustomDateDoesNotCallCfrAndReturnsTheTeleSupportValuesAsNull() {
        TestDataProvider.getStaticMock(Constants.ROLE_SHASTIYA_KORMI);
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();

        assertTeleSupportValuesAreNull(screeningService.getPatientCountOfUsers(request));
        verify(cfrServiceApiInterface, never()).getTeleSupportDashboardCount(any(), any(), any(), any());
    }

    @Test
    void requestWithOnlyAStartDateDoesNotCallCfr() {
        TestDataProvider.getStaticMock(Constants.ROLE_SHASTIYA_KORMI);
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        Map<String, OffsetDateTime> customDate = new HashMap<>();
        customDate.put(Constants.START_DATE, OffsetDateTime.parse("2026-11-01T00:00:00Z"));
        request.setCustomDate(customDate);

        assertTeleSupportValuesAreNull(screeningService.getPatientCountOfUsers(request));
        verify(cfrServiceApiInterface, never()).getTeleSupportDashboardCount(any(), any(), any(), any());
    }

    /** The dashboard counts keep their values; only the nine Tele Support values are null. */
    private static void assertTeleSupportValuesAreNull(DashboardDetails result) {
        List<DashboardKpiDTO> kpis = result.getKpis();
        Assertions.assertEquals(DashboardKpi.values().length, kpis.size());
        Assertions.assertEquals("4", kpis.get(0).getValue());
        Assertions.assertEquals("3", kpis.get(1).getValue());
        kpis.subList(0, TELE_SUPPORT_START).forEach(kpi -> Assertions.assertNotNull(kpi.getValue(), kpi.getKey()));
        kpis.subList(TELE_SUPPORT_START, kpis.size())
                .forEach(kpi -> Assertions.assertNull(kpi.getValue(), kpi.getKey()));
    }

    private static DashboardDetailsRequestDTO request() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setUserId("821672");
        request.setCustomDate(Map.of(Constants.START_DATE, OffsetDateTime.parse("2026-11-01T00:00:00.000Z"),
                Constants.END_DATE, OffsetDateTime.parse("2026-11-19T23:59:49.000Z")));
        return request;
    }

    private static TeleSupportDashboardCountDTO teleCounts() {
        TeleSupportDashboardCountDTO counts = new TeleSupportDashboardCountDTO();
        counts.setTotalCalls(120);
        counts.setSuccessfulCalls(90);
        counts.setUnsuccessfulCalls(30);
        counts.setAgreedToVisitUhc(60);
        counts.setNotAgreedToVisitUhc(25);
        counts.setCurrentTeleL2c(18);
        counts.setTotalTeleL2c(31);
        counts.setAverageCallDuration("03:24");
        counts.setAverageCallsPerDay(new BigDecimal("7.50"));
        return counts;
    }

    private static CfrServiceResponseDTO<TeleSupportDashboardCountDTO> envelope(TeleSupportDashboardCountDTO entity) {
        CfrServiceResponseDTO<TeleSupportDashboardCountDTO> response = new CfrServiceResponseDTO<>();
        response.setStatus(Boolean.TRUE);
        response.setResponseCode(200);
        response.setEntity(entity);
        return response;
    }
}

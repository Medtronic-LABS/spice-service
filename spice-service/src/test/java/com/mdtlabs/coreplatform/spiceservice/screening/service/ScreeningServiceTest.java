package com.mdtlabs.coreplatform.spiceservice.screening.service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.CfrServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import com.mdtlabs.coreplatform.spiceservice.patient.service.CommunityChiefdomVillageResolver;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScope;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScopeLookupException;
import com.mdtlabs.coreplatform.spiceservice.screening.service.impl.ScreeningServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceTest {
    @InjectMocks
    ScreeningServiceImpl screeningService;

    @Mock
    FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    CfrServiceApiInterface cfrServiceApiInterface;

    @Mock
    CommunityChiefdomVillageResolver communityChiefdomVillageResolver;

    @Test
    void getPatientCountOfUsers() {
        //given
        TestDataProvider.init();
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        DashboardDetails response = new DashboardDetails();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPatientCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request)).thenReturn(response);
        //then
        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(request);
        Assertions.assertNotNull(result);
        verify(communityChiefdomVillageResolver, never()).resolveVillageScope(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseDashboardCountResolvesTheTenantChiefdomScopeAndReturnsTheDiagnosisCounts() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        String token = CommonUtil.getAuthToken();
        String client = CommonUtil.getClient();
        Long tenantId = CommonUtil.getTenantId();
        when(communityChiefdomVillageResolver.resolveVillageScope(tenantId)).thenReturn(VillageScope.resolved(List.of(11L, 22L)));
        DashboardDetails response = new DashboardDetails();
        response.setRegistered(50);
        response.setMedicalReview(30);
        response.setHypertensionOnly(15L);
        response.setDiabetesOnly(10L);
        response.setHypertensionAndDiabetes(5L);
        when(fhirServiceApiInterface.getPatientCount(eq(token), eq(client),
                any(DashboardDetailsRequestDTO.class))).thenReturn(response);
        DashboardDetailsRequestDTO request = datedRequest();

        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(request);

        ArgumentCaptor<DashboardDetailsRequestDTO> requestCaptor = ArgumentCaptor.forClass(DashboardDetailsRequestDTO.class);
        verify(fhirServiceApiInterface).getPatientCount(eq(token), eq(client), requestCaptor.capture());
        verify(communityChiefdomVillageResolver).resolveVillageScope(tenantId);
        Assertions.assertEquals(List.of(11L, 22L), requestCaptor.getValue().getVillageIds());
        Assertions.assertEquals(request.getCustomDate(), requestCaptor.getValue().getCustomDate());
        Assertions.assertEquals(request.getUserId(), requestCaptor.getValue().getUserId());
        Assertions.assertEquals(50, result.getRegistered());
        Assertions.assertEquals(30, result.getMedicalReview());
        Assertions.assertEquals(15L, result.getHypertensionOnly());
        Assertions.assertEquals(10L, result.getDiabetesOnly());
        Assertions.assertEquals(5L, result.getHypertensionAndDiabetes());
        TestDataProvider.cleanUp();
    }

    @Test
    void aClientSuppliedVillageListIsReplacedByTheResolvedScope() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId())).thenReturn(VillageScope.resolved(List.of(11L)));
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(new DashboardDetails());
        DashboardDetailsRequestDTO request = datedRequest();
        request.setVillageIds(List.of(999L, 998L));

        screeningService.getPatientCountOfUsers(request);

        ArgumentCaptor<DashboardDetailsRequestDTO> requestCaptor = ArgumentCaptor.forClass(DashboardDetailsRequestDTO.class);
        verify(fhirServiceApiInterface).getPatientCount(any(), any(), requestCaptor.capture());
        Assertions.assertEquals(List.of(11L), requestCaptor.getValue().getVillageIds());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseWithAResolvedChiefdomThatHasNoVillagesGetsNumericZeroDiagnosisCounts() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId()))
                .thenReturn(VillageScope.resolved(List.of()));
        DashboardDetails response = new DashboardDetails();
        response.setRegistered(7);
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(response);

        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(datedRequest());

        ArgumentCaptor<DashboardDetailsRequestDTO> requestCaptor = ArgumentCaptor.forClass(DashboardDetailsRequestDTO.class);
        verify(fhirServiceApiInterface).getPatientCount(any(), any(), requestCaptor.capture());
        Assertions.assertNotNull(requestCaptor.getValue().getVillageIds());
        Assertions.assertTrue(requestCaptor.getValue().getVillageIds().isEmpty());
        Assertions.assertEquals(7, result.getRegistered());
        Assertions.assertEquals(0L, result.getHypertensionOnly());
        Assertions.assertEquals(0L, result.getDiabetesOnly());
        Assertions.assertEquals(0L, result.getHypertensionAndDiabetes());
        TestDataProvider.cleanUp();
    }

    @Test
    void successfulSearchesWithNoMatchingPatientsKeepNumericZeroNotNull() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId()))
                .thenReturn(VillageScope.resolved(List.of(11L)));
        DashboardDetails response = new DashboardDetails();
        response.setHypertensionOnly(0L);
        response.setDiabetesOnly(0L);
        response.setHypertensionAndDiabetes(0L);
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(response);

        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(datedRequest());

        Assertions.assertEquals(0L, result.getHypertensionOnly());
        Assertions.assertEquals(0L, result.getDiabetesOnly());
        Assertions.assertEquals(0L, result.getHypertensionAndDiabetes());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseWithAFailedFacilityOrVillageLookupGetsNullDiagnosisCountsAndUnaffectedOtherMetrics() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId()))
                .thenThrow(new VillageScopeLookupException("admin-service getVillageByDistrict failed",
                        new RuntimeException("admin down")));
        DashboardDetails response = new DashboardDetails();
        response.setScreened(3);
        response.setRegistered(7);
        response.setMedicalReview(2);
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(response);

        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(datedRequest());

        ArgumentCaptor<DashboardDetailsRequestDTO> requestCaptor = ArgumentCaptor.forClass(DashboardDetailsRequestDTO.class);
        verify(fhirServiceApiInterface).getPatientCount(any(), any(), requestCaptor.capture());
        Assertions.assertNull(requestCaptor.getValue().getVillageIds(),
                "an unknown scope must not reach fhir-mapper as an empty (zero) scope");
        Assertions.assertNull(result.getHypertensionOnly());
        Assertions.assertNull(result.getDiabetesOnly());
        Assertions.assertNull(result.getHypertensionAndDiabetes());
        Assertions.assertEquals(3, result.getScreened());
        Assertions.assertEquals(7, result.getRegistered());
        Assertions.assertEquals(2, result.getMedicalReview());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseWithAnUnresolvedScopeGetsNullDiagnosisCountsNotZero() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId()))
                .thenReturn(VillageScope.unresolved());
        DashboardDetails response = new DashboardDetails();
        response.setRegistered(7);
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(response);

        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(datedRequest());

        ArgumentCaptor<DashboardDetailsRequestDTO> requestCaptor = ArgumentCaptor.forClass(DashboardDetailsRequestDTO.class);
        verify(fhirServiceApiInterface).getPatientCount(any(), any(), requestCaptor.capture());
        Assertions.assertNull(requestCaptor.getValue().getVillageIds());
        Assertions.assertNull(result.getHypertensionOnly());
        Assertions.assertNull(result.getDiabetesOnly());
        Assertions.assertNull(result.getHypertensionAndDiabetes());
        Assertions.assertEquals(7, result.getRegistered());
        TestDataProvider.cleanUp();
    }

    @Test
    void anUnavailableScopeIsNeverReportedAsAllZeroCounts() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId()))
                .thenThrow(new VillageScopeLookupException("admin-service getHealthFacilitiy failed",
                        new RuntimeException("timeout")));
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(new DashboardDetails());

        DashboardDetails result = (DashboardDetails) screeningService.getPatientCountOfUsers(datedRequest());

        Assertions.assertTrue(Stream.of(result.getHypertensionOnly(), result.getDiabetesOnly(),
                result.getHypertensionAndDiabetes()).allMatch(Objects::isNull));
        TestDataProvider.cleanUp();
    }

    @Test
    void aDiagnosisSearchFailureInFhirMapperStillSurfacesAsAnErrorNotAZero() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId()))
                .thenReturn(VillageScope.resolved(List.of(11L)));
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenThrow(new RuntimeException("fhir-mapper 500"));
        DashboardDetailsRequestDTO request = datedRequest();

        Assertions.assertThrows(RuntimeException.class, () -> screeningService.getPatientCountOfUsers(request));
        TestDataProvider.cleanUp();
    }

    @Test
    void nonNurseRolesGetNoDiagnosisScopeAndNoVillageLookup() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(TestConstants.NAME);
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(new DashboardDetails());
        DashboardDetailsRequestDTO request = datedRequest();
        request.setVillageIds(List.of(999L));

        screeningService.getPatientCountOfUsers(request);

        ArgumentCaptor<DashboardDetailsRequestDTO> requestCaptor = ArgumentCaptor.forClass(DashboardDetailsRequestDTO.class);
        verify(fhirServiceApiInterface).getPatientCount(any(), any(), requestCaptor.capture());
        Assertions.assertNull(requestCaptor.getValue().getVillageIds());
        verify(communityChiefdomVillageResolver, never()).resolveVillageScope(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseDashboardCountStillUsesTheCommunityChiefdomScopeForNonCommunity() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        SelectedAppTypeContextHolder.set(Constants.NON_COMMUNITY);
        try {
            Long tenantId = CommonUtil.getTenantId();
            when(communityChiefdomVillageResolver.resolveVillageScope(tenantId)).thenReturn(VillageScope.resolved(List.of(11L)));
            when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                    .thenReturn(new DashboardDetails());

            screeningService.getPatientCountOfUsers(datedRequest());

            verify(communityChiefdomVillageResolver).resolveVillageScope(tenantId);
        } finally {
            SelectedAppTypeContextHolder.clear();
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void dashboardCountWithAnEmptyFhirMapperResponseThrows() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(ROLE_NURSE);
        when(communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId())).thenReturn(VillageScope.resolved(List.of(11L)));
        when(fhirServiceApiInterface.getPatientCount(any(), any(), any(DashboardDetailsRequestDTO.class)))
                .thenReturn(null);

        DashboardDetailsRequestDTO request = datedRequest();

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> screeningService.getPatientCountOfUsers(request));

        Assertions.assertEquals(1012, exception.getCode());
        TestDataProvider.cleanUp();
    }

    private DashboardDetailsRequestDTO datedRequest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setUserId("502713");
        request.setCustomDate(Map.of(com.mdtlabs.coreplatform.commonservice.common.Constants.START_DATE,
                OffsetDateTime.parse("2026-10-01T00:00:00Z"),
                com.mdtlabs.coreplatform.commonservice.common.Constants.END_DATE,
                OffsetDateTime.parse("2026-10-31T23:59:59Z")));
        return request;
    }

    @Test
    void getRmnchServiceCount() {
        //given
        TestDataProvider.init();
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        RmnchServiceCountDTO response = new RmnchServiceCountDTO();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getRmnchServiceCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request)).thenReturn(response);
        //then
        RmnchServiceCountDTO result = screeningService.getRmnchServiceCount(request);
        Assertions.assertNotNull(result);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPoDashboardCount_returnsFhirMapperResponse() {
        //given
        TestDataProvider.init();
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        PractitionerDashboardCountDTO response = new PractitionerDashboardCountDTO();
        response.setNcdReferred(3);
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPoDashboardCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request)).thenReturn(response);
        //then
        PractitionerDashboardCountDTO result = screeningService.getPoDashboardCount(request);
        Assertions.assertSame(response, result);
        Assertions.assertEquals(3, result.getNcdReferred());
        verify(fhirServiceApiInterface, never()).getFoDashboardCount(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getPoDashboardCount_nullResponse_throwsSpiceValidation() {
        //given
        TestDataProvider.init();
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPoDashboardCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request)).thenReturn(null);
        //then
        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> screeningService.getPoDashboardCount(request));
        Assertions.assertEquals(1012, exception.getCode());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFoDashboardCount_returnsTheSharedPoFoResponse() {
        //given
        TestDataProvider.init();
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        PractitionerDashboardCountDTO response = new PractitionerDashboardCountDTO();
        response.setNcdReferred(3);
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getFoDashboardCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request)).thenReturn(response);
        //then
        PractitionerDashboardCountDTO result = screeningService.getFoDashboardCount(request);
        Assertions.assertEquals(3, result.getNcdReferred());
        verify(fhirServiceApiInterface, never()).getPoDashboardCount(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFoDashboardCount_emptyResponse_throws() {
        //given
        TestDataProvider.init();
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getFoDashboardCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request)).thenReturn(null);
        //then
        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> screeningService.getFoDashboardCount(request));
        Assertions.assertEquals(1012, exception.getCode());
        TestDataProvider.cleanUp();
    }
}

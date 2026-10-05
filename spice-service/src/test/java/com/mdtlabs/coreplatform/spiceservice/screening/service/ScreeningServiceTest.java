package com.mdtlabs.coreplatform.spiceservice.screening.service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import com.mdtlabs.coreplatform.spiceservice.screening.service.impl.ScreeningServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceTest {
    @InjectMocks
    ScreeningServiceImpl screeningService;

    @Mock
    FhirServiceApiInterface fhirServiceApiInterface;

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
        DashboardDetails result = screeningService.getPatientCountOfUsers(request);
        Assertions.assertNotNull(result);
        TestDataProvider.cleanUp();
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

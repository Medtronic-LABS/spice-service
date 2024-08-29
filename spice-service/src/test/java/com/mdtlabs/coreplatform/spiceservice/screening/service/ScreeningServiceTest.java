package com.mdtlabs.coreplatform.spiceservice.screening.service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.screening.service.impl.ScreeningServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceTest {
    @InjectMocks
    ScreeningServiceImpl screeningService;

    @Mock
    FhirServiceApiInterface fhirServiceApiInterface;

    @Test
    void createScreeningLogTest() throws Exception {
        //init
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //given
        ScreeningLogRequestDTO requestDTO = new ScreeningLogRequestDTO();
        boolean response;

        //when
        when(fhirServiceApiInterface.screeningCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO))
                .thenReturn(TestConstants.TEST);

        response = screeningService.processScreeningLog(requestDTO);
        Assertions.assertTrue(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createScreeningLogTestWithException() {
        //init
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //given
        ScreeningLogRequestDTO requestDTO = new ScreeningLogRequestDTO();

        //when
        when(fhirServiceApiInterface.screeningCreate(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(null);

        Assertions.assertThrows(Exception.class, () ->
                screeningService.processScreeningLog(requestDTO));
        TestDataProvider.cleanUp();
    }
}

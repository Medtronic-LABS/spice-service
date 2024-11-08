package com.mdtlabs.coreplatform.spiceservice.screening.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.screening.service.impl.ScreeningServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceTest {
    @InjectMocks
    ScreeningServiceImpl screeningService;

    @Mock
    FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    CustomizedModulesService customizedModulesService;

    @Test
    void createScreeningLogTest() throws Exception {
        //init
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //given
        ScreeningLogRequestDTO requestDTO = new ScreeningLogRequestDTO();
        requestDTO.setCustomizedWorkflows(List.of(Map.of(Constants.ID, Constants.STRING_FIVE)));
        ScreeningLogResponseDTO response;

        //when
        doNothing().when(customizedModulesService).createCustomizedModules(requestDTO.getCustomizedWorkflows(),
                Constants.WORKFLOW_SCREENING, Constants.STRING_ONE, Constants.STRING_ONE);
        when(fhirServiceApiInterface.screeningCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO))
                .thenReturn(new ScreeningLogResponseDTO());

        response = screeningService.processScreeningLog(requestDTO, null);
        Assertions.assertNotNull(response);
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
                screeningService.processScreeningLog(requestDTO, null));
        TestDataProvider.cleanUp();
    }
}

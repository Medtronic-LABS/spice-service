package com.mdtlabs.coreplatform.spiceservice.deviceDetails.controller;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.DeviceDetailsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.DeviceDetails;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.controller.DeviceDetailsController;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.service.DeviceDetailsService;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;

import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeviceDetailsControllerTest {

    @InjectMocks
    private DeviceDetailsController deviceDetailsController;

    @Mock
    private DeviceDetailsService deviceDetailsService;

    @Mock
    private ModelMapper modelMapper;

    @Test
    void validateDeviceDetails() {
        DeviceDetailsDTO deviceDetailsDTO = new DeviceDetailsDTO();
        DeviceDetails entity = new DeviceDetails();
        when(modelMapper.map(deviceDetailsDTO, DeviceDetails.class)).thenReturn(entity);
        when(deviceDetailsService.validateDeviceDetails(entity, "2.4.1", "dev-1")).thenReturn(Map.of("id", 1L));
        deviceDetailsController.validateDeviceDetails(deviceDetailsDTO, "2.4.1", "dev-1", null);
        verify(deviceDetailsService).validateDeviceDetails(entity, "2.4.1", "dev-1");
    }

    @Test
    void validateDeviceDetailsFallsBackToLegacyDeviceIdHeader() {
        DeviceDetailsDTO deviceDetailsDTO = new DeviceDetailsDTO();
        DeviceDetails entity = new DeviceDetails();
        when(modelMapper.map(deviceDetailsDTO, DeviceDetails.class)).thenReturn(entity);
        deviceDetailsController.validateDeviceDetails(deviceDetailsDTO, null, " ", "legacy-1");
        verify(deviceDetailsService).validateDeviceDetails(entity, null, "legacy-1");
    }

    @Test
    void getDeviceByRefId() {
        //given
        String refId = TestConstants.STRING_ONE;
        DeviceDetails deviceDetails = new DeviceDetails();
        //when
        when(deviceDetailsService.getDeviceByRefId(refId)).thenReturn(deviceDetails);
        //then
        DeviceDetails response = deviceDetailsController.getDeviceByRefId(refId);
        Assertions.assertNotNull(response);
    }
}

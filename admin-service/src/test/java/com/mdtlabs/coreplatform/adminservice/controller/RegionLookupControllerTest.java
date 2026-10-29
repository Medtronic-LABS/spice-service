package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;
import com.mdtlabs.coreplatform.adminservice.service.RegionLookupService;

@ExtendWith(MockitoExtension.class)
class RegionLookupControllerTest {

    @InjectMocks
    private RegionLookupController controller;

    @Mock
    private RegionLookupService service;

    private final List<RegionOptionDTO> data = List.of(new RegionOptionDTO(1L, "A", 9L));

    @Test
    void divisions() {
        when(service.getDivisions()).thenReturn(data);
        SuccessResponse<RegionOptionDTO> r = controller.getDivisions();
        assertEquals(HttpStatus.OK, r.getStatusCode());
    }

    @Test
    void districts() {
        when(service.getDistricts(9L)).thenReturn(data);
        assertEquals(HttpStatus.OK, controller.getDistricts(9L).getStatusCode());
    }

    @Test
    void upazilas() {
        when(service.getUpazilas(9L)).thenReturn(data);
        assertEquals(HttpStatus.OK, controller.getUpazilas(9L).getStatusCode());
    }

    @Test
    void unions() {
        when(service.getUnions(9L)).thenReturn(data);
        assertEquals(HttpStatus.OK, controller.getUnions(9L).getStatusCode());
    }

    @Test
    void villages() {
        when(service.getVillages(9L)).thenReturn(data);
        assertEquals(HttpStatus.OK, controller.getVillages(9L).getStatusCode());
    }
}

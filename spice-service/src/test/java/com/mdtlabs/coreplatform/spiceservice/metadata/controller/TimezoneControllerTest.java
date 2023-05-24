package com.mdtlabs.coreplatform.spiceservice.metadata.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.common.model.entity.spice.Comorbidity;
import com.mdtlabs.coreplatform.common.service.GenericService;

@ExtendWith(MockitoExtension.class)
class TimezoneControllerTest {

    @InjectMocks
    private TimezoneController timezoneController;

    @Mock
    private GenericService genericService;

    @Test
    void testLine() {
        //when
        when(genericService.findById(anyLong())).thenReturn(null);

        //then
        ResponseEntity<Timezone> response = timezoneController.findById(1L);
        Assertions.assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }
}
package com.mdtlabs.coreplatform.spiceservice.immunisation.controller;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.immunisation.service.ImmunisationService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * Tests for {@link ImmunisationController}.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class ImmunisationControllerTest {

    @InjectMocks
    private ImmunisationController immunisationController;

    @Mock
    private ImmunisationService immunisationService;

    @Test
    void createImmunisation() {
        ImmunisationRequestDTO requestDTO = new ImmunisationRequestDTO();
        when(immunisationService.createOrUpdateImmunisation(requestDTO)).thenReturn(Map.of("id", "1"));

        SuccessResponse<Map<String, String>> response = immunisationController.createImmunisation(requestDTO);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(immunisationService).createOrUpdateImmunisation(requestDTO);
    }

    @Test
    void getImmunisation() {
        RequestDTO requestDTO = new RequestDTO();
        when(immunisationService.getImmunisation(requestDTO))
                .thenReturn(List.of(new ImmunisationDTO(), new ImmunisationDTO()));

        SuccessResponse<ImmunisationDTO> response = immunisationController.getImmunisation(requestDTO);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(immunisationService).getImmunisation(requestDTO);
    }

    @Test
    void getImmunisationSummary() {
        RequestDTO requestDTO = new RequestDTO();
        when(immunisationService.getImmunisationSummary(requestDTO)).thenReturn(new ImmunisationSummaryDTO());

        SuccessResponse<ImmunisationSummaryDTO> response = immunisationController.getImmunisationSummary(requestDTO);

        // Same status as before UHIS-2084, which app v1.1.3 was built against.
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(immunisationService).getImmunisationSummary(requestDTO);
    }

    @Test
    void createImmunisationSummary() {
        ImmunisationSummaryDTO request = new ImmunisationSummaryDTO();
        when(immunisationService.createImmunisationSummary(request)).thenReturn(Map.of("id", "1"));

        SuccessResponse<Map<String, String>> response = immunisationController.createImmunisationSummary(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(immunisationService).createImmunisationSummary(request);
    }
}

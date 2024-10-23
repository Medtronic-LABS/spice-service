package com.mdtlabs.coreplatform.spiceservice.prescription.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

/**
 * <p>
 * PrescriptionControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in PrescriptionController class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PrescriptionControllerTest {

    @InjectMocks
    PrescriptionController prescriptionController;

    @Mock
    PrescriptionService prescriptionRequestService;

    @Mock
    ObjectMapper mapper;

    @Mock
    private ObjectMapper objectMapper;

    @Test
    void getPrescriptions() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(prescriptionRequestService.getPrescriptions(requestDTO)).thenReturn(List.of(new PrescriptionDTO()));

        //then
        SuccessResponse<List<PrescriptionDTO>> response = prescriptionController.getPrescriptions(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void removePrescription() {
        //given
        PrescriptionRequestDTO requestDTO = new PrescriptionRequestDTO();

        //then
        SuccessResponse<Object> response = prescriptionController.removePrescription(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPrescribedDetails() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(prescriptionRequestService.getPrescribedDetails(requestDTO)).thenReturn(new PrescriptionHistoryDTO());

        //then
        SuccessResponse<PrescriptionHistoryDTO> response = prescriptionController.getPrescribedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPrescriptionHistoryList() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(prescriptionRequestService.getPrescriptionHistory(requestDTO)).thenReturn(List.of(new PrescriptionDTO()));

        //then
        SuccessResponse<PrescriptionDTO> response = prescriptionController.getPrescriptionHistoryList(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    public void testCreatePrescriptionRequest_Success() throws Exception {
        String prescriptionRequestJson = "{ \"signature\": \"someValue\" }";
        MockMultipartFile signatureFile = new MockMultipartFile("signature", "signature.pdf", "application/pdf", "signature content".getBytes());

        Map<String, String> responseMap = new HashMap<>();
        responseMap.put("status", "success");

        when(mapper.readValue(prescriptionRequestJson, PrescriptionRequestDTO.class)).thenReturn(new PrescriptionRequestDTO());
        prescriptionController.createPrescriptionRequest(prescriptionRequestJson, signatureFile);

        when(prescriptionRequestService.createMedicationRequest(any(PrescriptionRequestDTO.class))).thenReturn(responseMap);

        verify(prescriptionRequestService, times(1)).createMedicationRequest(any(PrescriptionRequestDTO.class));
    }
}

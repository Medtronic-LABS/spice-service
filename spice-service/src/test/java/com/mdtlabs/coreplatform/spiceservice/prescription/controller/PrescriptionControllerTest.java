package com.mdtlabs.coreplatform.spiceservice.prescription.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.multipart.MultipartFile;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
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
    void createPrescriptionRequest() throws IOException {
        //given
        MultipartFile multipartFile = Mockito.mock(MultipartFile.class);
        PrescriptionRequestDTO prescriptionRequestDTO = new PrescriptionRequestDTO();
        prescriptionRequestDTO.setSignatureFile(multipartFile);

        //when
        when(objectMapper.readValue(Constants.PRESCRIPTION_REQUEST, PrescriptionRequestDTO.class)).thenReturn(prescriptionRequestDTO);
        when(prescriptionRequestService.createMedicationRequest(prescriptionRequestDTO)).thenReturn(new HashMap<String, String>());

        //then
        Assertions.assertThrows(SpiceValidation.class, () -> prescriptionController.createPrescriptionRequest(Constants.PRESCRIPTION_REQUEST, multipartFile));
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
}

package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.controller;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpReviewResultDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service.NcdFollowUpService;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NcdFollowUpControllerTest {

    @InjectMocks
    private NcdFollowUpController ncdFollowUpController;

    @Mock
    private NcdFollowUpService ncdFollowUpService;

    @Test
    void createNcdFollowUp_whenAllReviewsSucceed_returnsCreated() {
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        NcdFollowUpResponseDTO responseDto = successfulResponse();
        when(ncdFollowUpService.createNcdFollowUp(request)).thenReturn(responseDto);

        SuccessResponse<NcdFollowUpResponseDTO> response = ncdFollowUpController.createNcdFollowUp(request);

        Assertions.assertEquals(HttpStatus.CREATED, response.getStatusCode());
        SuccessMessage<NcdFollowUpResponseDTO> body = (SuccessMessage<NcdFollowUpResponseDTO>) response.getBody();
        Assertions.assertNotNull(body);
        Assertions.assertEquals("NCD follow-up recorded successfully.", body.getMessage());
        NcdFollowUpResponseDTO entity = (NcdFollowUpResponseDTO) body.getEntity();
        Assertions.assertEquals("member-1", entity.getId());
        Assertions.assertEquals("patient-fhir-1", entity.getPatientId());
        Assertions.assertNull(entity.getMedicalReviews().get(0).getError());
    }

    @Test
    void createNcdFollowUp_whenReviewFails_returnsCreatedWithPartialMessageAndPatientIds() {
        NcdFollowUpRequestDTO request = new NcdFollowUpRequestDTO();
        NcdFollowUpResponseDTO responseDto = successfulResponse();
        responseDto.getMedicalReviews().get(0).setError("review failed");
        when(ncdFollowUpService.createNcdFollowUp(request)).thenReturn(responseDto);

        SuccessResponse<NcdFollowUpResponseDTO> response = ncdFollowUpController.createNcdFollowUp(request);

        Assertions.assertEquals(HttpStatus.CREATED, response.getStatusCode());
        SuccessMessage<NcdFollowUpResponseDTO> body = (SuccessMessage<NcdFollowUpResponseDTO>) response.getBody();
        Assertions.assertNotNull(body);
        Assertions.assertEquals(
                "NCD follow-up recorded with one or more review failures. Retry failed entries using id/patientId.",
                body.getMessage());
        NcdFollowUpResponseDTO entity = (NcdFollowUpResponseDTO) body.getEntity();
        Assertions.assertEquals("member-1", entity.getId());
        Assertions.assertEquals("patient-fhir-1", entity.getPatientId());
        Assertions.assertEquals("review failed", entity.getMedicalReviews().get(0).getError());
    }

    private static NcdFollowUpResponseDTO successfulResponse() {
        NcdFollowUpReviewResultDTO review = new NcdFollowUpReviewResultDTO();
        review.setVisitEncounterId("visit-shell-1");
        review.setMedicalReviewEncounterId("ncd-review-1");
        NcdFollowUpResponseDTO response = new NcdFollowUpResponseDTO();
        response.setId("member-1");
        response.setPatientId("patient-fhir-1");
        response.setStatus("created");
        response.setMedicalReviews(List.of(review));
        return response;
    }

}

package com.mdtlabs.coreplatform.spiceservice.prescription.controller;

import java.io.IOException;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;


/**
 * <p>
 * Controller class for managing medication request.
 * This controller is responsible for handling HTTP requests related to medication request.
 * </p>
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@RestController
@RequestMapping(value = "/prescription-request")
@Validated
public class PrescriptionController {

    @Autowired
    PrescriptionService prescriptionRequestService;

    /**
     * Endpoint for creating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/list")
    public SuccessResponse<PrescriptionRequestDTO> getPrescriptionRequest(@RequestBody RequestDTO requestDTO){
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_STATUS, prescriptionRequestService.getPrescriptionRequest(requestDTO) ,HttpStatus.OK);
    }

    /**
     * Creates prescription with signature. 
     * 
     * @param prescriptionRequest
     * @param signatureFile
     * @return SuccessResponse<Map<String, String>>
     */
    @PostMapping("/create")
    public SuccessResponse<Map<String, String>> createPrescriptionRequest(@RequestParam("requestbody") String prescriptionRequest,
                                            @RequestParam("signature") MultipartFile signatureFile) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            PrescriptionRequestDTO prescriptionRequestDto = mapper.readValue(prescriptionRequest,
                    PrescriptionRequestDTO.class);
            prescriptionRequestDto.setSignatureFile(signatureFile);
            return new SuccessResponse<>(SuccessCode.PRESCRIPTION_STATUS, prescriptionRequestService.createMedicationRequest(prescriptionRequestDto), HttpStatus.OK);
        } catch (JsonMappingException mappingException) {
            Logger.logError(mappingException);
            throw new SpiceValidation(1514, mappingException.getMessage());
        } catch (JsonProcessingException processingException) {
            Logger.logError(processingException);
            throw new SpiceValidation(1514, processingException.getMessage());
        } catch (IOException iOException) {
            Logger.logError(iOException);
            throw new SpiceValidation(1514, iOException.getMessage());
        }
    }

    /**
     * Gets prescription history.
     * 
     * @param requestDTO
     * @return PrescriptionRequestDTO 
     */
    @PostMapping("/history-details")
    public SuccessResponse<PrescriptionHistoryDTO> getPrescriptionHistory(@RequestBody MedicalReviewRequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_STATUS, prescriptionRequestService.getPrescribedDates(requestDTO), HttpStatus.OK);
    }   
    
    /**
     * Gets prescription history list.
     * 
     * @param requestDTO
     * @return List<PrescriptionDTO>
     */
    @PostMapping("/history-list")
    public SuccessResponse<PrescriptionDTO> getPrescriptionHistoryList(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_STATUS, prescriptionRequestService.getPrescriptionHistory(requestDTO), HttpStatus.OK);
    }
}

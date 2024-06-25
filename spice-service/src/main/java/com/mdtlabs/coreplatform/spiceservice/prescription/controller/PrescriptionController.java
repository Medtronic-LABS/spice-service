package com.mdtlabs.coreplatform.spiceservice.prescription.controller;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
     * Endpoint for listing prescriptions
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/list")
    public SuccessResponse<List<PrescriptionDTO>> getPrescriptions(@RequestBody RequestDTO requestDTO){
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_LIST, prescriptionRequestService.getPrescriptions(requestDTO) ,HttpStatus.OK);
    }

    /**
     * Creates prescription with signature. 
     *
     * @param prescriptionRequest
     * @param signatureFile
     * @return SuccessResponse<Map < String, String>>
     */
    @PostMapping("/create")
    public SuccessResponse<Map<String, String>> createPrescriptionRequest(@RequestParam(Constants.PRESCRIPTION_REQUEST) String prescriptionRequest,
                                                                          @RequestParam(Constants.SIGNATURE) MultipartFile signatureFile) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            PrescriptionRequestDTO prescriptionRequestDto = mapper.readValue(prescriptionRequest, PrescriptionRequestDTO.class);
            prescriptionRequestDto.setSignatureFile(signatureFile);
            return new SuccessResponse<>(SuccessCode.PRESCRIPTION_CREATE_STATUS, prescriptionRequestService.createMedicationRequest(prescriptionRequestDto), HttpStatus.OK);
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
     * Remove prescription by id
     *
     * @param prescriptionRequestDTO - PrescriptionRequestDTO
     */
    @PostMapping("/remove")
    public SuccessResponse<Object> removePrescription(@RequestBody PrescriptionRequestDTO prescriptionRequestDTO) {
        prescriptionRequestService.removePrescription(prescriptionRequestDTO);
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_REMOVE_STATUS, HttpStatus.OK);
    }

    /**
     * Get Patient's prescription data
     * 
     * @param requestDTO
     * @return PrescriptionRequestDTO 
     */
    @PostMapping("/prescribed-details")
    public SuccessResponse<PrescriptionHistoryDTO> getPrescribedDetails(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_HISTORY_DETAILS, prescriptionRequestService.getPrescribedDetails(requestDTO), HttpStatus.OK);
    }   
    
    /**
     * Get prescription history list.
     * 
     * @param requestDTO
     * @return List<PrescriptionDTO>
     */
    @PostMapping("/history-list")
    public SuccessResponse<PrescriptionDTO> getPrescriptionHistoryList(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.PRESCRIPTION_HISTORY_LIST, prescriptionRequestService.getPrescriptionHistory(requestDTO), HttpStatus.OK);
    }
}

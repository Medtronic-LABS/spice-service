package com.mdtlabs.coreplatform.spiceservice.telesupport.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportPatientRecordDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.telesupport.service.TeleSupportService;

/**
 * REST controller for Tele Support patient record endpoints.
 */
@RestController
@RequestMapping("/tele-support")
public class TeleSupportController {

    private final TeleSupportService teleSupportService;

    public TeleSupportController(TeleSupportService teleSupportService) {
        this.teleSupportService = teleSupportService;
    }

    /**
     * Fetches the Tele Support patient record shown when a follow-up card or call button is opened.
     *
     * @param request request containing {@code patientTrackId} (RelatedPerson FHIR id) and optional
     *                {@code type} (follow-up list category: SCREENED, OVERDUE, MISSED_VISIT, LTF, REFERRED);
     *                TeleCounsellors may also send {@code upazilaId} to scope the read to one district partition
     * @return aggregated bio data, clinical history, and call history
     */
    @PostMapping("/patient-record")
    public SuccessResponse<TeleSupportPatientRecordDTO> getPatientRecord(@RequestBody RequestDTO request) {
        TeleSupportPatientRecordDTO response = teleSupportService.getPatientRecord(
                request.getPatientTrackId(), request.getType(), request.getUpazilaId());
        return new SuccessResponse<>(SuccessCode.GET_PATIENT_DETAILS, response, HttpStatus.OK);
    }
}

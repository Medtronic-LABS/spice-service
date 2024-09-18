package com.mdtlabs.coreplatform.spiceservice.screening.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.screening.service.ScreeningService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 *     Controller class handling screening-related endpoints.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@RestController
@RequestMapping("/screening")
public class ScreeningController {
    private final ScreeningService screeningService;

    @Autowired
    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    /**
     * <p>
     *     Endpoint for processing the screening log details and saved in FHIR Server
     * </p>
     *
     * @param request The screening log request DTO received in the request body.
     *
     * @return A String containing the created screening log fhir details.
     */
    @PostMapping("/create")
    public SuccessResponse<Boolean> processScreeningLog(@RequestBody ScreeningLogRequestDTO request) throws Exception {
        return new SuccessResponse<>(SuccessCode.SCREENING_LOG_CREATED, screeningService.processScreeningLog(request), HttpStatus.OK);
    }

    /**
     * <p>
     * Method used to get the user's patient count details for given fhir id.
     * <p/>
     *
     * @param request Patient request DTO
     * @return Patient dashboard count information.
     */
    @PostMapping("/dashboard-count")
    public SuccessResponse<DashboardDetails> getCountOfUser(@RequestBody DashboardDetailsRequestDTO request) throws RuntimeException{
        return new SuccessResponse<>(SuccessCode.PATIENTS_COUNT_FETCHED, screeningService.getPatientCountOfUsers(request), HttpStatus.OK);
    }
}

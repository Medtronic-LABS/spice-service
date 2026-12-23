package com.mdtlabs.coreplatform.spiceservice.immunisation.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.immunisation.service.ImmunisationService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * Controller for handling immunisation-related requests.
 * <p>
 * This controller provides endpoints for managing immunisation, including listing, creating,
 * and retrieving immunisation details and creating summary.
 * It leverages the {@link ImmunisationService} for the business logic associated with each operation.
 * </p>
 *
 * @author Premkalyan Sekar
 * @since Created on Feb 14, 2025.
 */
@RestController
@RequestMapping(value = "/immunisation")
@Validated
public class ImmunisationController {

    private final ImmunisationService immunisationService;

    public ImmunisationController(ImmunisationService immunisationService) {
        this.immunisationService = immunisationService;
    }

    /**
     * <p>
     *     Create or Update the patient Immunisation resource and its details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to create immunisation.
     * @return SuccessResponse containing the retrieved {@link Map<String, String>}.
     */
    @PostMapping("/create")
    public SuccessResponse<Map<String, String>> createImmunisation(@RequestBody ImmunisationRequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.IMMUNISATION_CREATED_STATUS,
                immunisationService.createOrUpdateImmunisation(requestDTO), HttpStatus.CREATED);
    }

    /**
     * <p>
     *     Retrieves the list of Immunisation details with respect to patient details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to fetch immunisation details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationDTO}.
     */
    @PostMapping("/list")
    public SuccessResponse<ImmunisationDTO> getImmunisation(@RequestBody RequestDTO requestDTO) {
        List<ImmunisationDTO> resultantData = immunisationService.getImmunisation(requestDTO);
        return new SuccessResponse<>(SuccessCode.IMMUNISATION_LIST, resultantData,
                Long.valueOf(resultantData.size()), HttpStatus.OK);
    }

    /**
     * <p>
     *     Get the immunisation summary details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to get immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    @PostMapping("/detail")
    public SuccessResponse<ImmunisationSummaryDTO> getImmunisationSummary(@RequestBody RequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.IMMUNISATION_DETAILS,
                immunisationService.getImmunisationSummary(requestDTO), HttpStatus.CREATED);
    }

    /**
     * <p>
     *     Method used to Create the immunisation summary details.
     * </p>
     *
     * @param request  - RequestDTO holds param data to create immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    @PostMapping("/summary-create")
    public SuccessResponse<Map<String, String>> createImmunisationSummary(@RequestBody ImmunisationSummaryDTO request) {
        return new SuccessResponse<>(SuccessCode.IMMUNISATION_SUMMARY_CREATE,
                immunisationService.createImmunisationSummary(request), HttpStatus.CREATED);
    }
}

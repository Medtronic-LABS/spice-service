package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.screening.service.ScreeningService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;


/**
 * <p>
 *   Service implementation for handling screening related operations.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@Service
public class ScreeningServiceImpl implements ScreeningService {
    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final CustomizedModulesService customizedModulesService;

    @Autowired
    public ScreeningServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, CustomizedModulesService customizedModulesService) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.customizedModulesService = customizedModulesService;
    }

    /**
     * {@inheritDoc}
     */
    public BioDataDTO processScreeningLog(ScreeningLogRequestDTO request) throws Exception {
        BioDataDTO response = fhirServiceApiInterface.screeningCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
        if (Objects.nonNull(response)) {
            createCustomizedModules(request);
            return response;
        } else {
            throw new Exception("Error during screening log creation in fhir server");
        }
    }

    private void createCustomizedModules(ScreeningLogRequestDTO screeningLogRequestDTO) {
        if (!Objects.isNull(screeningLogRequestDTO.getCustomizedWorkflows())
                && !screeningLogRequestDTO.getCustomizedWorkflows().isEmpty()) {
            if (Objects.isNull(screeningLogRequestDTO.getRelatedPersonFhirId())) {
                throw new DataNotFoundException(8001);
            }
            customizedModulesService.createCustomizedModules(screeningLogRequestDTO.getCustomizedWorkflows(),
                    Constants.WORKFLOW_SCREENING, screeningLogRequestDTO.getRelatedPersonFhirId(), screeningLogRequestDTO.getFhirId());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DashboardDetails getPatientCountOfUsers(DashboardDetailsRequestDTO request) throws RuntimeException {
        DashboardDetails response = fhirServiceApiInterface.getPatientCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request);
        if (Objects.isNull(response)) {
            throw new RuntimeException("Error during retrieving patient count from fhir server");
        }
        return response;
    }
}

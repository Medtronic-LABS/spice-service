package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.CustomizedModulesService;
import com.mdtlabs.coreplatform.spiceservice.screening.service.ScreeningService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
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
    public boolean processScreeningLog(ScreeningLogRequestDTO request) throws Exception {
        Map<String, List<String>> response = fhirServiceApiInterface.screeningCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);

        if (Objects.nonNull(response)) {
            request.setFhirId(response.containsKey(Constants.PATIENT) && Objects.nonNull(response.get(Constants.PATIENT))? response.get(Constants.PATIENT).getFirst() : null);
            request.setRelatedPersonFhirId(response.containsKey(Constants.RELATED_PERSON) && Objects.nonNull(response.get(Constants.RELATED_PERSON))? response.get(Constants.RELATED_PERSON).getFirst() : null);
            createCustomizedModules(request);
            return true;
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
}

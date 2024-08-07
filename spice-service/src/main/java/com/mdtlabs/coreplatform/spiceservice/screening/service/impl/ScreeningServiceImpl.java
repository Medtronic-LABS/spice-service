package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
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

    @Autowired
    public ScreeningServiceImpl(FhirServiceApiInterface fhirServiceApiInterface) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
    }

    /**
     * {@inheritDoc}
     */
    public boolean processScreeningLog(ScreeningLogRequestDTO request) throws Exception {
        String response = fhirServiceApiInterface.screeningCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
        if (Objects.nonNull(response)) {
            return true;
        } else {
            throw new Exception("Error during screening log creation in fhir server");
        }
    }
}

package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SkDashboardServiceCountDTO;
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
    @Override
    public DashboardDetails getPatientCountOfUsers(DashboardDetailsRequestDTO request) throws SpiceValidation {
        DashboardDetails response = fhirServiceApiInterface.getPatientCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request);
        if (Objects.isNull(response)) {
            throw new SpiceValidation(1012);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public RmnchServiceCountDTO getRmnchServiceCount(DashboardDetailsRequestDTO request) throws SpiceValidation {
        RmnchServiceCountDTO response = fhirServiceApiInterface.getRmnchServiceCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request);
        if (Objects.isNull(response)) {
            throw new SpiceValidation(1012);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SkDashboardServiceCountDTO getSkDashboardServiceCount(DashboardDetailsRequestDTO request) throws SpiceValidation {
        SkDashboardServiceCountDTO response = fhirServiceApiInterface.getSkDashboardServiceCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request);
        if (Objects.isNull(response)) {
            throw new SpiceValidation(1012);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PractitionerDashboardCountDTO getPoDashboardCount(DashboardDetailsRequestDTO request) throws SpiceValidation {
        return requireDashboardCount(fhirServiceApiInterface.getPoDashboardCount(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PractitionerDashboardCountDTO getFoDashboardCount(DashboardDetailsRequestDTO request) throws SpiceValidation {
        return requireDashboardCount(fhirServiceApiInterface.getFoDashboardCount(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request));
    }

    /** Shared by the PO and FO dashboards, which return the same response from fhir-mapper. */
    private PractitionerDashboardCountDTO requireDashboardCount(PractitionerDashboardCountDTO response)
            throws SpiceValidation {
        if (Objects.isNull(response)) {
            throw new SpiceValidation(1012);
        }
        return response;
    }
}

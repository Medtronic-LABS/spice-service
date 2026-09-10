package com.mdtlabs.coreplatform.spiceservice.screening.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RmnchServiceCountDTO;

/**
 * <p>
 *   Service for handling screening related operations.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
public interface ScreeningService {

    /**
     * <p>
     * Method used to get the patient count for user using fhir id.
     * <p/>
     *
     * @param request Patient request DTO
     * @return {@link DashboardDetails} Patient count like screened, enrolled and assessed information.
     */
    DashboardDetails getPatientCountOfUsers(DashboardDetailsRequestDTO request);

    /**
     * <p>
     * Method used to get the RMNCH services count for a user within a date range, fetched from
     * the FHIR server. Used to validate the RMNCH services count shown on the SK App Dashboard.
     * <p/>
     *
     * @param request Patient request DTO containing the user id and date range.
     * @return {@link RmnchServiceCountDTO} RMNCH services count, overall and by assessment type.
     */
    RmnchServiceCountDTO getRmnchServiceCount(DashboardDetailsRequestDTO request);
}

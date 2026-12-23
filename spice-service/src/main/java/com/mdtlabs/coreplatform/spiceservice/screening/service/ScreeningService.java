package com.mdtlabs.coreplatform.spiceservice.screening.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PractitionerDashboardCountDTO;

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
     * <p>
     * For the NURSE role the result also carries the Hypertension Only, Diabetes Only and Both counts
     * of patients registered in the request's date range, scoped to the tenant's facility chiefdom.
     * <p/>
     *
     * @param request Patient request DTO
     * @return {@link DashboardDetails} Patient count like screened, enrolled and assessed information, or for HE and
     * both TeleCounsellor roles {@link DashboardKpiDetails} with only the Tele Support KPIs.
     */
    DashboardKpiDetails getPatientCountOfUsers(DashboardDetailsRequestDTO request);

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

    /**
     * <p>
     * Method used to get every metric shown on the SK App Dashboard for a user within a date
     * range, optionally scoped to a single SS (Shasthya Shebika), fetched from the FHIR server.
     * <p/>
     *
     * @param request Patient request DTO containing the user id, date range, and optional SS id.
     * @return {@link SkDashboardServiceCountDTO} SK dashboard services count.
     */
    SkDashboardServiceCountDTO getSkDashboardServiceCount(DashboardDetailsRequestDTO request);

    /**
     * <p>
     * Method used to get the PO dashboard counts for the PO's optional SK and SS selection, fetched
     * from fhir-mapper. Authorization of {@code poId}/{@code skId} is enforced there, not here.
     * </p>
     *
     * @param request Dashboard request containing the PO's FHIR id, optional SK/SS ids and date range.
     * @return {@link PractitionerDashboardCountDTO} PO dashboard counts.
     * @throws com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation (1012) when
     *         fhir-mapper returns no response.
     */
    PractitionerDashboardCountDTO getPoDashboardCount(DashboardDetailsRequestDTO request);

    /**
     * <p>
     * Method used to get the FO dashboard counts for the FO's optional SK and SS selection, fetched
     * from fhir-mapper. Same response and authorization model as {@link #getPoDashboardCount}, keyed
     * by {@code foId} instead of {@code poId}.
     * </p>
     *
     * @param request Dashboard request containing the FO's FHIR id, optional SK/SS ids and date range.
     * @return {@link PractitionerDashboardCountDTO} FO dashboard counts.
     * @throws com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation (1012) when
     *         fhir-mapper returns no response.
     */
    PractitionerDashboardCountDTO getFoDashboardCount(DashboardDetailsRequestDTO request);
}

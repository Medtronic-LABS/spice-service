package com.mdtlabs.coreplatform.spiceservice.screening.controller;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SkDashboardServiceCountDTO;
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
     * Method used to get the user's patient count details for given fhir id. For the NURSE role this
     * includes the Hypertension Only, Diabetes Only and Both counts of patients registered in the
     * request's From/To date range. HE and both TeleCounsellor roles get only the Tele Support {@code kpis}.
     * <p/>
     *
     * @param request Patient request DTO
     * @return Patient dashboard count information, or only the Tele Support KPIs for HE and the TeleCounsellors.
     */
    @PostMapping("/dashboard-count")
    public SuccessResponse<DashboardKpiDetails> getCountOfUser(@RequestBody DashboardDetailsRequestDTO request) throws SpiceValidation {
        return new SuccessResponse<>(SuccessCode.PATIENTS_COUNT_FETCHED, screeningService.getPatientCountOfUsers(request), HttpStatus.OK);
    }

    /**
     * <p>
     * Method used to get the RMNCH services count for a given user and date range, to validate
     * the RMNCH services count shown on the SK App Dashboard.
     * <p/>
     *
     * @param request Patient request DTO containing the user id and date range.
     * @return RMNCH services count information.
     */
    @PostMapping("/rmnch-service-count")
    public SuccessResponse<RmnchServiceCountDTO> getRmnchServiceCount(@RequestBody DashboardDetailsRequestDTO request) throws SpiceValidation {
        return new SuccessResponse<>(SuccessCode.RMNCH_SERVICE_COUNT_FETCHED, screeningService.getRmnchServiceCount(request), HttpStatus.OK);
    }

    /**
     * <p>
     * Method used to get every metric shown on the SK App Dashboard for a given user and date
     * range, optionally scoped to a single SS (Shasthya Shebika), to validate the SK App
     * Dashboard's counts.
     * <p/>
     *
     * @param request Patient request DTO containing the user id, date range, and optional SS id.
     * @return SK dashboard services count information.
     */
    @PostMapping("/sk-dashboard-count")
    public SuccessResponse<SkDashboardServiceCountDTO> getSkDashboardServiceCount(@RequestBody DashboardDetailsRequestDTO request) throws SpiceValidation {
        return new SuccessResponse<>(SuccessCode.SK_DASHBOARD_SERVICE_COUNT_FETCHED, screeningService.getSkDashboardServiceCount(request), HttpStatus.OK);
    }

    /**
     * <p>
     * Gets the PO dashboard counts, optionally scoped to a selected SK and SS.
     * </p>
     * <p>
     * <b>Authorization:</b> this service does not authorize {@code poId}/{@code skId}. PO is a mobile
     * role, so the gateway's per-API role check is bypassed for it; the request is proxied to
     * fhir-mapper, which rejects with 403 (code 1039) any non-bypass caller asking for another
     * practitioner's dashboard or for an SK outside their own team.
     * </p>
     *
     * @param request Dashboard request carrying {@code poId} (FHIR Practitioner id), the optional
     *                internal {@code skId}/{@code ssId} and the date range.
     * @return {@link PractitionerDashboardCountDTO} PO dashboard counts.
     */
    @PostMapping("/po-dashboard-count")
    public SuccessResponse<PractitionerDashboardCountDTO> getPoDashboardCount(@RequestBody DashboardDetailsRequestDTO request) throws SpiceValidation {
        return new SuccessResponse<>(SuccessCode.PO_DASHBOARD_COUNT_FETCHED,
                screeningService.getPoDashboardCount(request), HttpStatus.OK);
    }

    /**
     * <p>
     * Gets the FO dashboard counts, optionally scoped to a selected SK and SS. Same response and
     * authorization model as {@link #getPoDashboardCount}: this service does not authorize
     * {@code foId}/{@code skId}; fhir-mapper does.
     * </p>
     *
     * @param request Dashboard request carrying {@code foId} (FHIR Practitioner id), the optional
     *                internal {@code skId}/{@code ssId} and the date range.
     * @return {@link PractitionerDashboardCountDTO} FO dashboard counts.
     */
    @PostMapping("/fo-dashboard-count")
    public SuccessResponse<PractitionerDashboardCountDTO> getFoDashboardCount(@RequestBody DashboardDetailsRequestDTO request) throws SpiceValidation {
        return new SuccessResponse<>(SuccessCode.FO_DASHBOARD_COUNT_FETCHED,
                screeningService.getFoDashboardCount(request), HttpStatus.OK);
    }
}

package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.CfrServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CfrServiceResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.DashboardKpi;
import com.mdtlabs.coreplatform.spiceservice.patient.service.CommunityChiefdomVillageResolver;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScope;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScopeLookupException;
import com.mdtlabs.coreplatform.spiceservice.screening.service.ScreeningService;

import feign.FeignException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;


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

    /** Roles that see the Tele Support KPIs on the dashboard (UHIS-3838). */
    private static final Set<String> TELE_SUPPORT_ROLES = Set.of(Constants.ROLE_NURSE, Constants.ROLE_HE,
            Constants.ROLE_CHCP, Constants.ROLE_SHASTIYA_KORMI, Constants.ROLE_TECHNICAL_TELECOUNSELOR,
            Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR);

    /**
     * HE and both TeleCounsellor roles: their Tele Support KPIs are scoped by the request's upazilas and follow-up
     * type, and their response is only the nine Tele Support KPIs, without the patient counts.
     */
    private static final Set<String> HE_AND_TELECOUNSELLOR_ROLES = Set.of(Constants.ROLE_HE,
            Constants.ROLE_TECHNICAL_TELECOUNSELOR, Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR);

    /** Roles whose Tele Support KPIs may be narrowed by {@code followUpType}: HE, both TeleCounsellors and NURSE. */
    private static final Set<String> FOLLOW_UP_TYPE_ROLES = Set.of(Constants.ROLE_HE,
            Constants.ROLE_TECHNICAL_TELECOUNSELOR, Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR, Constants.ROLE_NURSE);

    private static final String TELE_SUPPORT_COUNTS_UNAVAILABLE =
            "Tele Support dashboard counts unavailable from cfr-service; the Tele Support KPIs are returned as null";

    private static final String TELE_SUPPORT_PERIOD_MISSING =
            "Dashboard request has no customDate startDate/endDate; the Tele Support KPIs are returned as null";

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final CfrServiceApiInterface cfrServiceApiInterface;

    private final CommunityChiefdomVillageResolver communityChiefdomVillageResolver;

    @Autowired
    public ScreeningServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
            CfrServiceApiInterface cfrServiceApiInterface,
            CommunityChiefdomVillageResolver communityChiefdomVillageResolver) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.cfrServiceApiInterface = cfrServiceApiInterface;
        this.communityChiefdomVillageResolver = communityChiefdomVillageResolver;
    }

    /**
     * {@inheritDoc}
     * <p>
     * For the NURSE role the diagnosis KPIs need the tenant's chiefdom villages. When that scope cannot be
     * established (a failed admin-service lookup, or no usable facility/chiefdom) the three diagnosis counts
     * are returned as {@code null} (unavailable) and no diagnosis search is made; they are never a numeric
     * zero, which is reserved for a resolved scope with no matching patients. The other dashboard metrics are
     * unaffected.
     * </p>
     * <p>
     * For the Tele Support roles (UHIS-3838) the response also carries {@code kpis}: Follow-up, Registered and the
     * three diagnosis counts (same values as the top-level fields, as strings), then the nine Tele Support KPIs, which cfr-service calculates from the report database for the authenticated user over the
     * {@code customDate} days. When cfr-service fails or the request has no {@code customDate}, the Tele Support
     * values are {@code null} and the rest of the dashboard is still returned.
     * </p>
     * <p>
     * For HE and both TeleCounsellor roles (UHIS-4064) the request's {@code upazilaIds} and {@code followUpType}
     * are passed on to cfr-service, and the response is a {@link DashboardKpiDetails} with only the nine Tele
     * Support KPIs: none of the patient counts (screened, registered, the diagnosis counts, ...) is returned, so
     * fhir-mapper is not called. NURSE passes on {@code followUpType} only and keeps all fourteen entries. CHCP and
     * SK ignore both fields and keep all fourteen entries.
     * </p>
     */
    @Override
    public DashboardKpiDetails getPatientCountOfUsers(DashboardDetailsRequestDTO request) throws SpiceValidation {
        if (hasAnyRole(HE_AND_TELECOUNSELLOR_ROLES)) {
            return new DashboardKpiDetails(teleSupportKpis(teleSupportCounts(request, true).orElse(null)));
        }
        // Diagnosis scope for the nurse cards: the tenant's chiefdom villages, null when it is unavailable
        // or the role is not NURSE (fhir-mapper then runs no diagnosis search). Any value the client sent is
        // replaced.
        boolean nurse = isNurse();
        Optional<List<Long>> diagnosisScope = nurse ? resolveDiagnosisVillageIds() : Optional.empty();
        request.setVillageIds(diagnosisScope.orElse(null));
        DashboardDetails response = fhirServiceApiInterface.getPatientCount(CommonUtil.getAuthToken()
                , CommonUtil.getClient(), request);
        if (Objects.isNull(response)) {
            throw new SpiceValidation(1012);
        }
        if (nurse && diagnosisScope.isEmpty()) {
            markDiagnosisCountsUnavailable(response);
        }
        if (hasAnyRole(TELE_SUPPORT_ROLES)) {
            response.setKpis(dashboardKpis(response, request));
        }
        return response;
    }

    /**
     * @return the five patient-count cards (same values as the top-level fields), then the nine Tele Support KPIs
     */
    private List<DashboardKpiDTO> dashboardKpis(DashboardDetails counts, DashboardDetailsRequestDTO request) {
        List<DashboardKpiDTO> patientCounts = List.of(
                DashboardKpi.MEDICAL_REVIEW.withValue(asText(counts.getMedicalReview())),
                DashboardKpi.REGISTERED.withValue(asText(counts.getRegistered())),
                DashboardKpi.HYPERTENSION_ONLY.withValue(asText(counts.getHypertensionOnly())),
                DashboardKpi.DIABETES_ONLY.withValue(asText(counts.getDiabetesOnly())),
                DashboardKpi.HYPERTENSION_AND_DIABETES.withValue(asText(counts.getHypertensionAndDiabetes())));
        List<DashboardKpiDTO> teleSupport = teleSupportKpis(teleSupportCounts(request, false).orElse(null));
        return Stream.concat(patientCounts.stream(), teleSupport.stream()).toList();
    }

    /**
     * @param tele the cfr-service counts, {@code null} when unavailable (every value is then {@code null})
     * @return the nine Tele Support KPIs in display order
     */
    private static List<DashboardKpiDTO> teleSupportKpis(TeleSupportDashboardCountDTO tele) {
        return List.of(
                DashboardKpi.TOTAL_CALLS.withValue(teleValue(tele, TeleSupportDashboardCountDTO::getTotalCalls)),
                DashboardKpi.SUCCESSFUL_CALLS.withValue(teleValue(tele, TeleSupportDashboardCountDTO::getSuccessfulCalls)),
                DashboardKpi.UNSUCCESSFUL_CALLS.withValue(
                        teleValue(tele, TeleSupportDashboardCountDTO::getUnsuccessfulCalls)),
                DashboardKpi.AGREED_TO_VISIT_UHC.withValue(
                        teleValue(tele, TeleSupportDashboardCountDTO::getAgreedToVisitUhc)),
                DashboardKpi.NOT_AGREED_TO_VISIT_UHC.withValue(
                        teleValue(tele, TeleSupportDashboardCountDTO::getNotAgreedToVisitUhc)),
                DashboardKpi.CURRENT_TELE_L2C.withValue(teleValue(tele, TeleSupportDashboardCountDTO::getCurrentTeleL2c)),
                DashboardKpi.TOTAL_TELE_L2C.withValue(teleValue(tele, TeleSupportDashboardCountDTO::getTotalTeleL2c)),
                DashboardKpi.AVERAGE_CALL_DURATION.withValue(
                        teleValue(tele, TeleSupportDashboardCountDTO::getAverageCallDuration)),
                DashboardKpi.AVERAGE_CALLS_PER_DAY.withValue(
                        teleValue(tele, TeleSupportDashboardCountDTO::getAverageCallsPerDay)));
    }

    /**
     * @return the field's value as a string, or {@code null} when the Tele Support counts are unavailable
     */
    private static String teleValue(TeleSupportDashboardCountDTO tele,
            Function<TeleSupportDashboardCountDTO, Object> field) {
        return Objects.isNull(tele) ? null : asText(field.apply(tele));
    }

    /**
     * @return the value as shown on a card: a decimal in plain notation keeping its decimals, {@code null} stays
     * {@code null} (unavailable, e.g. the nurse diagnosis counts without a resolved village scope)
     */
    private static String asText(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        return Objects.isNull(value) ? null : String.valueOf(value);
    }

    /**
     * @param heOrTeleCounsellor whether the request's upazilas are passed on (the follow-up type also goes for
     *                           NURSE); both are sent as received, and cfr-service normalises and validates them
     * @return the cfr-service counts, or empty when there is no period or cfr-service fails; both are logged
     */
    private Optional<TeleSupportDashboardCountDTO> teleSupportCounts(DashboardDetailsRequestDTO request,
            boolean heOrTeleCounsellor) {
        Optional<TeleSupportDashboardRequestDTO> period = teleSupportPeriod(request.getCustomDate());
        if (period.isEmpty()) {
            Logger.logWarn(TELE_SUPPORT_PERIOD_MISSING);
            return Optional.empty();
        }
        if (heOrTeleCounsellor) {
            period.get().setUpazilaIds(request.getUpazilaIds());
        }
        if (hasAnyRole(FOLLOW_UP_TYPE_ROLES)) {
            period.get().setFollowUpType(request.getFollowUpType());
        }
        try {
            CfrServiceResponseDTO<TeleSupportDashboardCountDTO> response = cfrServiceApiInterface
                    .getTeleSupportDashboardCount(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                            CommonUtil.getTenantId(), period.get());
            Optional<TeleSupportDashboardCountDTO> counts = Optional.ofNullable(response)
                    .map(CfrServiceResponseDTO::getEntity);
            if (counts.isEmpty()) {
                Logger.logError(TELE_SUPPORT_COUNTS_UNAVAILABLE);
            }
            return counts;
        } catch (FeignException.BadRequest | FeignException.Forbidden rejected) {
            // The request itself was refused (an unknown followUpType, an upazila not assigned to the user): the
            // app gets cfr-service's status and message through ServicesExceptionHandler, not null KPIs.
            throw rejected;
        } catch (FeignException exception) {
            Logger.logError(TELE_SUPPORT_COUNTS_UNAVAILABLE, exception);
            return Optional.empty();
        }
    }

    /**
     * The app sends each selected day as that calendar day at 00:00:00 / 23:59:59 stamped UTC (it copies the
     * local year, month and day into a UTC calendar), so the date as sent is the Bangladesh day cfr-service
     * expects. Converting the instant to Asia/Dhaka would move the end of the period to the next day.
     */
    private static Optional<TeleSupportDashboardRequestDTO> teleSupportPeriod(Map<String, OffsetDateTime> customDate) {
        if (Objects.isNull(customDate)) {
            return Optional.empty();
        }
        OffsetDateTime start = customDate.get(Constants.START_DATE);
        OffsetDateTime end = customDate.get(Constants.END_DATE);
        if (Objects.isNull(start) || Objects.isNull(end)) {
            return Optional.empty();
        }
        return Optional.of(new TeleSupportDashboardRequestDTO(start.toLocalDate().toString(),
                end.toLocalDate().toString()));
    }

    /**
     * @return the chiefdom village ids (possibly empty when the chiefdom has no villages), or an empty
     * Optional when the scope is unavailable because the lookup failed or could not be resolved. Failures
     * are logged by the resolver, so nothing is logged again here.
     */
    private Optional<List<Long>> resolveDiagnosisVillageIds() {
        try {
            VillageScope scope = communityChiefdomVillageResolver.resolveVillageScope(CommonUtil.getTenantId());
            return scope.resolved() ? Optional.of(scope.villageIds()) : Optional.empty();
        } catch (VillageScopeLookupException _) {
            return Optional.empty();
        }
    }

    private void markDiagnosisCountsUnavailable(DashboardDetails response) {
        response.setHypertensionOnly(null);
        response.setDiabetesOnly(null);
        response.setHypertensionAndDiabetes(null);
    }

    private boolean isNurse() {
        return hasAnyRole(Set.of(Constants.ROLE_NURSE));
    }

    private static boolean hasAnyRole(Set<String> roleNames) {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getRoles())) {
            return false;
        }
        return user.getRoles().stream()
                .map(RoleDTO::getName)
                .filter(Objects::nonNull)
                .anyMatch(name -> roleNames.stream().anyMatch(name::equalsIgnoreCase));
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

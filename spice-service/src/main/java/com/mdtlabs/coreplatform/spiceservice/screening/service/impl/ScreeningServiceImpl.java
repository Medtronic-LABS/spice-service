package com.mdtlabs.coreplatform.spiceservice.screening.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.spiceservice.patient.service.CommunityChiefdomVillageResolver;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScope;
import com.mdtlabs.coreplatform.spiceservice.patient.service.VillageScopeLookupException;
import com.mdtlabs.coreplatform.spiceservice.screening.service.ScreeningService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;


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

    private final CommunityChiefdomVillageResolver communityChiefdomVillageResolver;

    @Autowired
    public ScreeningServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
            CommunityChiefdomVillageResolver communityChiefdomVillageResolver) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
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
     */
    @Override
    public DashboardDetails getPatientCountOfUsers(DashboardDetailsRequestDTO request) throws SpiceValidation {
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
        return response;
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
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getRoles())) {
            return false;
        }
        return user.getRoles().stream()
                .map(RoleDTO::getName)
                .anyMatch(Constants.ROLE_NURSE::equalsIgnoreCase);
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

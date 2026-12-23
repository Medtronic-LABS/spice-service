package com.mdtlabs.coreplatform.adminservice.service.geoscope;

import java.util.Collection;

import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * Resolves and enforces geographic scope for Area Manager and Divisional Manager users.
 */
public interface GeoScopeService {

    GeoScope resolveForCurrentUser();

    boolean isGeoScopedWithNoAccess();

    void applyHealthFacilityListScope(SearchRequestDTO request);

    void assertHealthFacilityAccessible(HealthFacility healthFacility);

    /**
     * Throws {@code ForbiddenException} unless the location is inside the current user's scope. For a
     * District- or Division-scoped user the upazila ({@code chiefdomId}), when given, must also lie in one of the
     * user's districts, not only the district (UHIS-3796). Unscoped users always pass.
     */
    void assertDistrictAndChiefdomAccessible(Long districtId, Long chiefdomId);

    /**
     * Throws {@code ForbiddenException} unless every existing union ({@code village}) in {@code villageIds} is
     * inside the current user's scope: its upazila for a chiefdom-scoped user, its district otherwise. Unknown ids
     * are ignored. Unscoped users always pass (UHIS-3796).
     */
    void assertVillagesAccessible(Collection<Long> villageIds);

    /**
     * True when the current user holds the role {@code roleName}, judged by the token's roles and, because those can
     * be stale (a role granted after the session started), by the user's active roles in the database. False for an
     * anonymous caller.
     */
    boolean currentUserHasRole(String roleName);
}

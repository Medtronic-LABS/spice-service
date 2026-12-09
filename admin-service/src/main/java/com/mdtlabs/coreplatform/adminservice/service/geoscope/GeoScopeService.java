package com.mdtlabs.coreplatform.adminservice.service.geoscope;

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

    void assertDistrictAndChiefdomAccessible(Long districtId, Long chiefdomId);
}

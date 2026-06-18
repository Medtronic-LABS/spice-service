package com.mdtlabs.coreplatform.adminservice.service.geoscope;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserDistrictRepository;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * Resolves allowed district/chiefdom IDs for AM/DM/HO from {@code user_chiefdom} and {@code user_district}.
 */
@Service
public class GeoScopeServiceImpl implements GeoScopeService {

    private static final int FORBIDDEN_ERROR_CODE = 1001;

    private final UserChiefdomRepository userChiefdomRepository;
    private final UserDistrictRepository userDistrictRepository;
    private final ChiefdomRepository chiefdomRepository;

    public GeoScopeServiceImpl(UserChiefdomRepository userChiefdomRepository,
                               UserDistrictRepository userDistrictRepository,
                               ChiefdomRepository chiefdomRepository) {
        this.userChiefdomRepository = userChiefdomRepository;
        this.userDistrictRepository = userDistrictRepository;
        this.chiefdomRepository = chiefdomRepository;
    }

    @Override
    public GeoScope resolveForCurrentUser() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (user == null || user.getId() == null) {
            return GeoScope.unrestricted();
        }
        if (hasRole(user, Constants.ROLE_AREA_MANAGER)) {
            List<Long> chiefdomIds = distinctIds(userChiefdomRepository.findChiefdomIdsByUserId(user.getId()));
            List<Long> districtIds = deriveDistrictIdsFromChiefdoms(chiefdomIds);
            return GeoScope.areaManager(chiefdomIds, districtIds);
        }
        if (hasRole(user, Constants.ROLE_DIVISIONAL_MANAGER)) {
            List<Long> districtIds = distinctIds(userDistrictRepository.findDistrictIdsByUserId(user.getId()));
            return GeoScope.divisionalManager(districtIds);
        }
        if (hasRole(user, Constants.ROLE_HO)) {
            List<Long> districtIds = distinctIds(userDistrictRepository.findDistrictIdsByUserId(user.getId()));
            return GeoScope.headOffice(districtIds);
        }
        return GeoScope.unrestricted();
    }

    @Override
    public boolean isGeoScopedWithNoAccess() {
        return resolveForCurrentUser().hasNoAccess();
    }

    @Override
    public void applyHealthFacilityListScope(SearchRequestDTO request) {
        GeoScope scope = resolveForCurrentUser();
        if (!scope.isGeoScoped()) {
            return;
        }
        if (scope.hasNoAccess()) {
            request.setDistrictIds(List.of(-1L));
            request.setChiefdomIds(List.of(-1L));
            return;
        }
        if (scope.getScopeType() == GeoScope.ScopeType.AREA_MANAGER) {
            applyAreaManagerListScope(request, scope);
        } else {
            applyDivisionalManagerListScope(request, scope);
        }
    }

    @Override
    public void assertHealthFacilityAccessible(HealthFacility healthFacility) {
        if (healthFacility == null) {
            return;
        }
        GeoScope scope = resolveForCurrentUser();
        if (!scope.isGeoScoped()) {
            return;
        }
        if (scope.hasNoAccess()) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
        Long chiefdomId = healthFacility.getChiefdom() != null ? healthFacility.getChiefdom().getId() : null;
        Long districtId = healthFacility.getDistrict() != null ? healthFacility.getDistrict().getId() : null;
        assertDistrictAndChiefdomAccessible(districtId, chiefdomId, scope);
    }

    @Override
    public void assertDistrictAndChiefdomAccessible(Long districtId, Long chiefdomId) {
        assertDistrictAndChiefdomAccessible(districtId, chiefdomId, resolveForCurrentUser());
    }

    private void assertDistrictAndChiefdomAccessible(Long districtId, Long chiefdomId, GeoScope scope) {
        if (!scope.isGeoScoped()) {
            return;
        }
        if (scope.hasNoAccess()) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
        if (scope.getScopeType() == GeoScope.ScopeType.AREA_MANAGER) {
            if (chiefdomId == null || !scope.getChiefdomIds().contains(chiefdomId)) {
                throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
            }
            return;
        }
        if (districtId == null || !scope.getDistrictIds().contains(districtId)) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
    }

    private void applyAreaManagerListScope(SearchRequestDTO request, GeoScope scope) {
        request.setChiefdomIds(mergeFilterIds(request.getChiefdomIds(), scope.getChiefdomIds()));
        if (request.getDistrictIds() != null && !request.getDistrictIds().isEmpty()) {
            request.setDistrictIds(mergeFilterIds(request.getDistrictIds(), scope.getDistrictIds()));
        }
    }

    private void applyDivisionalManagerListScope(SearchRequestDTO request, GeoScope scope) {
        request.setDistrictIds(mergeFilterIds(request.getDistrictIds(), scope.getDistrictIds()));
        if (request.getChiefdomIds() != null && !request.getChiefdomIds().isEmpty()) {
            List<Long> allowedChiefdomIds = findChiefdomIdsInDistricts(scope.getDistrictIds(), request.getCountryId());
            request.setChiefdomIds(mergeFilterIds(request.getChiefdomIds(), allowedChiefdomIds));
        }
    }

    private List<Long> mergeFilterIds(List<Long> requested, List<Long> allowed) {
        if (allowed == null || allowed.isEmpty()) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
        if (requested == null || requested.isEmpty()) {
            return new ArrayList<>(allowed);
        }
        Set<Long> allowedSet = new HashSet<>(allowed);
        Set<Long> requestedSet = new HashSet<>(requested);
        if (!allowedSet.containsAll(requestedSet)) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
        return requested.stream().filter(allowedSet::contains).distinct().toList();
    }

    private List<Long> deriveDistrictIdsFromChiefdoms(List<Long> chiefdomIds) {
        if (chiefdomIds == null || chiefdomIds.isEmpty()) {
            return List.of();
        }
        return chiefdomRepository.findAllById(chiefdomIds).stream()
                .map(Chiefdom::getDistrictId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private List<Long> findChiefdomIdsInDistricts(List<Long> districtIds, Long countryId) {
        if (districtIds == null || districtIds.isEmpty() || countryId == null) {
            return List.of();
        }
        return chiefdomRepository.findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(
                        countryId, districtIds).stream()
                .map(Chiefdom::getId)
                .distinct()
                .toList();
    }

    private List<Long> distinctIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private boolean hasRole(UserContextDTO user, String roleName) {
        List<RoleDTO> roles = user.getRoles();
        if (roles == null || roles.isEmpty()) {
            return false;
        }
        return roles.stream().anyMatch(role -> roleName.equals(role.getName()));
    }
}

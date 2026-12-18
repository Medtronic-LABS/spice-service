package com.mdtlabs.coreplatform.adminservice.service.geoscope;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserDistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserDivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScopeResolver;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

/**
 * Resolves allowed district/chiefdom IDs for AM/DM/HO from {@code user_chiefdom} and {@code user_district}.
 */
@Service
public class GeoScopeServiceImpl implements GeoScopeService {

    private static final int FORBIDDEN_ERROR_CODE = 1001;

    private final UserChiefdomRepository userChiefdomRepository;
    private final UserDistrictRepository userDistrictRepository;
    private final UserDivisionRepository userDivisionRepository;
    private final ChiefdomRepository chiefdomRepository;
    private final DistrictRepository districtRepository;
    private final UserRepository userRepository;
    private final VillageRepository villageRepository;

    public GeoScopeServiceImpl(UserChiefdomRepository userChiefdomRepository,
                               UserDistrictRepository userDistrictRepository,
                               UserDivisionRepository userDivisionRepository,
                               ChiefdomRepository chiefdomRepository,
                               DistrictRepository districtRepository,
                               UserRepository userRepository,
                               VillageRepository villageRepository) {
        this.userChiefdomRepository = userChiefdomRepository;
        this.userDistrictRepository = userDistrictRepository;
        this.userDivisionRepository = userDivisionRepository;
        this.chiefdomRepository = chiefdomRepository;
        this.districtRepository = districtRepository;
        this.userRepository = userRepository;
        this.villageRepository = villageRepository;
    }

    @Override
    public GeoScope resolveForCurrentUser() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (user == null || user.getId() == null) {
            return GeoScope.unrestricted();
        }
        return GeoScopeResolver.resolve(effectiveRoles(user),
                () -> userChiefdomRepository.findChiefdomIdsByUserId(user.getId()),
                this::deriveDistrictIdsFromChiefdoms,
                () -> userDistrictRepository.findDistrictIdsByUserId(user.getId()),
                () -> userDivisionRepository.findDivisionIdsByUserId(user.getId()),
                districtRepository::findDistrictIdsByDivisionIdIn);
    }

    /**
     * The token's {@code geoScopeLevel} can be missing entirely (a role granted after the session
     * started) or present-but-null (a pre-deploy session). Either way, trusting only the token
     * means those roles are silently treated as unscoped (unrestricted) instead of falling back to
     * the database, which is a fail-open regression. So this always cross-checks the user's
     * current active roles' real {@code geo_scope_level} values in the database and adds any level
     * not already reflected in the token; {@link GeoScopeResolver} just takes the highest level
     * found across all entries, so an extra correct entry alongside a stale/null one is enough to
     * fix it. This also works for any role (not just AM/DM/HO) purely from seed data, with no name
     * list.
     */
    private List<RoleDTO> effectiveRoles(UserContextDTO user) {
        List<RoleDTO> roles = new ArrayList<>(user.getRoles() == null ? List.of() : user.getRoles());
        for (String geoScopeLevel : userRepository.findActiveGeoScopeLevelsByUserId(user.getId())) {
            RoleDTO fallbackRole = new RoleDTO();
            fallbackRole.setGeoScopeLevel(geoScopeLevel);
            roles.add(fallbackRole);
        }
        return roles;
    }

    @Override
    public boolean isGeoScopedWithNoAccess() {
        return resolveForCurrentUser().hasNoAccess();
    }

    @Override
    public boolean currentUserHasRole(String roleName) {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (user == null || user.getId() == null) {
            return false;
        }
        boolean inToken = user.getRoles() != null
                && user.getRoles().stream().anyMatch(role -> roleName.equalsIgnoreCase(role.getName()));
        return inToken || userRepository.existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(user.getId(), roleName);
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
        if (scope.getScopeType() == GeoScope.ScopeType.CHIEFDOM) {
            applyChiefdomScopedListScope(request, scope);
        } else {
            applyDistrictScopedListScope(request, scope);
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
        GeoScope scope = resolveForCurrentUser();
        assertDistrictAndChiefdomAccessible(districtId, chiefdomId, scope);
        assertChiefdomInScopedDistricts(chiefdomId, scope);
    }

    /**
     * A District- or Division-scoped check above looks at the district only, so a request pairing an assigned
     * district with an upazila of another district would pass. This closes that gap for request ids.
     */
    private void assertChiefdomInScopedDistricts(Long chiefdomId, GeoScope scope) {
        if (!scope.isGeoScoped() || scope.getScopeType() == GeoScope.ScopeType.CHIEFDOM || chiefdomId == null) {
            return;
        }
        Chiefdom chiefdom = chiefdomRepository.findById(chiefdomId).orElse(null);
        if (chiefdom == null || !scope.getDistrictIds().contains(chiefdom.getDistrictId())) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
    }

    @Override
    public void assertVillagesAccessible(Collection<Long> villageIds) {
        if (villageIds == null || villageIds.isEmpty()) {
            return;
        }
        GeoScope scope = resolveForCurrentUser();
        if (!scope.isGeoScoped()) {
            return;
        }
        if (scope.hasNoAccess()) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
        List<Long> ids = villageIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        boolean chiefdomScoped = scope.getScopeType() == GeoScope.ScopeType.CHIEFDOM;
        for (Village village : villageRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true)) {
            boolean inScope = chiefdomScoped ? scope.getChiefdomIds().contains(village.getChiefdomId())
                    : scope.getDistrictIds().contains(village.getDistrictId());
            if (!inScope) {
                throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
            }
        }
    }

    private void assertDistrictAndChiefdomAccessible(Long districtId, Long chiefdomId, GeoScope scope) {
        if (!scope.isGeoScoped()) {
            return;
        }
        if (scope.hasNoAccess()) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
        if (scope.getScopeType() == GeoScope.ScopeType.CHIEFDOM) {
            if (chiefdomId == null || !scope.getChiefdomIds().contains(chiefdomId)) {
                throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
            }
            return;
        }
        if (districtId == null || !scope.getDistrictIds().contains(districtId)) {
            throw new ForbiddenException(FORBIDDEN_ERROR_CODE);
        }
    }

    private void applyChiefdomScopedListScope(SearchRequestDTO request, GeoScope scope) {
        request.setChiefdomIds(mergeFilterIds(request.getChiefdomIds(), scope.getChiefdomIds()));
        if (request.getDistrictIds() != null && !request.getDistrictIds().isEmpty()) {
            request.setDistrictIds(mergeFilterIds(request.getDistrictIds(), scope.getDistrictIds()));
        }
    }

    private void applyDistrictScopedListScope(SearchRequestDTO request, GeoScope scope) {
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

}

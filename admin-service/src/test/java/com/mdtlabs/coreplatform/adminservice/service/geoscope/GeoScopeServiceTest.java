package com.mdtlabs.coreplatform.adminservice.service.geoscope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserDistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserDivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScopeResolver;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;

@ExtendWith(MockitoExtension.class)
class GeoScopeServiceTest {

    @InjectMocks
    private GeoScopeServiceImpl geoScopeService;

    @Mock
    private UserChiefdomRepository userChiefdomRepository;

    @Mock
    private UserDistrictRepository userDistrictRepository;

    @Mock
    private UserDivisionRepository userDivisionRepository;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private VillageRepository villageRepository;

    private MockedStatic<UserContextHolder> userContextHolderMock;

    @BeforeEach
    void setUp() {
        userContextHolderMock = Mockito.mockStatic(UserContextHolder.class);
        Mockito.lenient().when(userRepository.findActiveGeoScopeLevelsByUserId(org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(List.of());
    }

    @AfterEach
    void tearDown() {
        userContextHolderMock.close();
    }

    @Test
    void resolveForCurrentUser_returnsUnrestrictedForNonScopedRole() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertFalse(scope.isGeoScoped());
    }

    @Test
    void resolveForCurrentUser_returnsAreaManagerScopeFromUserChiefdom() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L, 20L));

        Chiefdom chiefdom10 = buildChiefdom(10L, 100L);
        Chiefdom chiefdom20 = buildChiefdom(20L, 200L);
        when(chiefdomRepository.findAllById(List.of(10L, 20L))).thenReturn(List.of(chiefdom10, chiefdom20));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.CHIEFDOM, scope.getScopeType());
        assertEquals(List.of(10L, 20L), scope.getChiefdomIds());
        assertEquals(List.of(100L, 200L), scope.getDistrictIds());
    }

    @Test
    void resolveForCurrentUser_returnsDivisionalManagerScopeFromUserDistrict() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L, 200L));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.DISTRICT, scope.getScopeType());
        assertEquals(List.of(100L, 200L), scope.getDistrictIds());
    }

    @Test
    void resolveForCurrentUser_returnsHeadOfficeScopeFromUserDistrict() {
        UserContextDTO user = userWithRole(Constants.ROLE_HO);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L, 200L));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.DISTRICT, scope.getScopeType());
        assertEquals(List.of(100L, 200L), scope.getDistrictIds());
    }

    /**
     * No seeded role uses DIVISION after UHIS-3896, but the level is kept for a future role that needs
     * whole divisions, so its resolution is still covered here with a role that exists only in this test.
     */
    @Test
    void resolveForCurrentUser_returnsDivisionScopeFromUserDivision() {
        UserContextDTO user = userWithRoleAtLevel("FUTURE_DIVISION_ROLE", GeoScopeResolver.LEVEL_DIVISION);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDivisionRepository.findDivisionIdsByUserId(1L)).thenReturn(List.of(7L));
        when(districtRepository.findDistrictIdsByDivisionIdIn(List.of(7L))).thenReturn(List.of(100L));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.DIVISION, scope.getScopeType());
        assertEquals(List.of(7L), scope.getDivisionIds());
        assertEquals(List.of(100L), scope.getDistrictIds());
    }

    /**
     * UHIS-3896 acceptance criteria: a telecounselor tagged to a division and one of its districts is
     * limited to that district in the facility list, not every district in the division.
     */
    @Test
    void applyHealthFacilityListScope_telecounselorIsLimitedToAssignedDistrictsNotWholeDivision() {
        UserContextDTO user = userWithRole(Constants.ROLE_TECHNICAL_TELECOUNSELOR);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        lenient().when(userDivisionRepository.findDivisionIdsByUserId(1L)).thenReturn(List.of(7L));
        lenient().when(districtRepository.findDistrictIdsByDivisionIdIn(List.of(7L)))
                .thenReturn(List.of(100L, 200L, 300L));
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(200L));

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(GeoScope.ScopeType.DISTRICT, geoScopeService.resolveForCurrentUser().getScopeType());
        assertEquals(List.of(200L), request.getDistrictIds());
    }

    /**
     * UHIS-3896: a non-technical telecounselor with a division but no district has no access, instead of
     * the whole division it had under DIVISION scope.
     */
    @Test
    void isGeoScopedWithNoAccess_telecounselorWithDivisionButNoDistrict() {
        UserContextDTO user = userWithRole(Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        lenient().when(userDivisionRepository.findDivisionIdsByUserId(1L)).thenReturn(List.of(7L));
        lenient().when(districtRepository.findDistrictIdsByDivisionIdIn(List.of(7L))).thenReturn(List.of(100L));
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of());

        assertTrue(geoScopeService.isGeoScopedWithNoAccess());
    }

    /**
     * UHIS-3593 acceptance criteria: a role created through seed data only (geo_scope_level +
     * user_division rows), never referenced by name anywhere in this class or GeoScopeResolver,
     * must still get filtered correctly - purely from its geo_scope_level.
     */
    @Test
    void resolveForCurrentUser_scopesBrandNewSeedOnlyDivisionRoleWithNoCodeChange() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        Role seedOnlyRole = new Role();
        seedOnlyRole.setName("DSO_TEST_SEED_ONLY_ROLE");
        seedOnlyRole.setGeoScopeLevel(GeoScopeResolver.LEVEL_DIVISION);
        user.setRoles(List.of(seedOnlyRole));
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDivisionRepository.findDivisionIdsByUserId(1L)).thenReturn(List.of(9L));
        when(districtRepository.findDistrictIdsByDivisionIdIn(List.of(9L))).thenReturn(List.of(5L));

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(5L), request.getDistrictIds());
    }

    /**
     * UHIS-3593 P1 fix: a session created before this role's geoScopeLevel existed carries the
     * role with a null level (not missing from the token - the role name is still there). Before
     * the fix this was silently treated as unrestricted (fail-open). The database fallback must
     * kick in even though the role name is present in the token.
     */
    @Test
    void resolveForCurrentUser_staleTokenRolePresentWithNullLevel_fallsBackToDatabase() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        Role staleAreaManagerRole = new Role();
        staleAreaManagerRole.setName(Constants.ROLE_AREA_MANAGER);
        staleAreaManagerRole.setGeoScopeLevel(null);
        user.setRoles(List.of(staleAreaManagerRole));
        Chiefdom assignedChiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userRepository.findActiveGeoScopeLevelsByUserId(1L))
                .thenReturn(List.of(GeoScopeResolver.LEVEL_CHIEFDOM));
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(assignedChiefdom));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.CHIEFDOM, scope.getScopeType());
        assertEquals(List.of(10L), scope.getChiefdomIds());
    }

    /**
     * UHIS-3593 P1 fix: a role granted after the session started is missing from the token
     * entirely (not just null-leveled). The database fallback is driven by the user's current DB
     * state, not by a hardcoded role-name list, so this also works for any role - not just
     * AM/DM/HO.
     */
    @Test
    void resolveForCurrentUser_roleMissingFromTokenEntirely_fallsBackToDatabaseForAnyRole() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setRoles(List.of());
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userRepository.findActiveGeoScopeLevelsByUserId(1L))
                .thenReturn(List.of(GeoScopeResolver.LEVEL_DISTRICT));
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L, 200L));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.DISTRICT, scope.getScopeType());
        assertEquals(List.of(100L, 200L), scope.getDistrictIds());
    }

    @Test
    void applyHealthFacilityListScope_setsAllowedChiefdomsForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));

        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(10L), request.getChiefdomIds());
    }

    @Test
    void applyHealthFacilityListScope_rejectsOutOfScopeChiefdomForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));

        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setChiefdomIds(List.of(99L));

        assertThrows(ForbiddenException.class, () -> geoScopeService.applyHealthFacilityListScope(request));
    }

    @Test
    void applyHealthFacilityListScope_setsAllowedDistrictsForDivisionalManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(100L), request.getDistrictIds());
    }

    @Test
    void applyHealthFacilityListScope_setsAllowedDistrictsForHeadOffice() {
        UserContextDTO user = userWithRole(Constants.ROLE_HO);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(100L), request.getDistrictIds());
    }

    @Test
    void assertHealthFacilityAccessible_allowsInScopeAreaManagerFacility() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom assignedChiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(assignedChiefdom));

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setChiefdom(assignedChiefdom);

        geoScopeService.assertHealthFacilityAccessible(healthFacility);
    }

    @Test
    void assertHealthFacilityAccessible_rejectsOutOfScopeAreaManagerFacility() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom assignedChiefdom = buildChiefdom(10L, 100L);
        Chiefdom outOfScopeChiefdom = buildChiefdom(99L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(assignedChiefdom));

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setChiefdom(outOfScopeChiefdom);

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertHealthFacilityAccessible(healthFacility));
    }

    @Test
    void assertHealthFacilityAccessible_rejectsOutOfScopeDivisionalManagerFacility() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setDistrict(buildDistrict(200L));

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertHealthFacilityAccessible(healthFacility));
    }

    @Test
    void resolveForCurrentUser_returnsUnrestrictedWhenUserIsNull() {
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(null);

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertFalse(scope.isGeoScoped());
    }

    @Test
    void resolveForCurrentUser_returnsUnrestrictedWhenUserIdIsNull() {
        UserContextDTO user = new UserContextDTO();
        user.setId(null);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertFalse(scope.isGeoScoped());
    }

    @Test
    void resolveForCurrentUser_returnsUnrestrictedWhenRolesAreNull() {
        UserContextDTO user = mock(UserContextDTO.class);
        when(user.getId()).thenReturn(1L);
        when(user.getRoles()).thenReturn(null);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertFalse(scope.isGeoScoped());
    }

    @Test
    void resolveForCurrentUser_returnsUnrestrictedWhenUserHasNoRoles() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertFalse(scope.isGeoScoped());
    }

    @Test
    void resolveForCurrentUser_deduplicatesNullChiefdomIdsForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(Arrays.asList(10L, null, 10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertEquals(List.of(10L), scope.getChiefdomIds());
    }

    @Test
    void resolveForCurrentUser_returnsEmptyDistrictsWhenNoChiefdomsAssigned() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(null);

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertTrue(scope.hasNoAccess());
        assertEquals(List.of(), scope.getChiefdomIds());
        assertEquals(List.of(), scope.getDistrictIds());
    }

    @Test
    void resolveForCurrentUser_skipsChiefdomsWithNullDistrictId() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L, 20L));

        Chiefdom chiefdomWithoutDistrict = buildChiefdom(10L, null);
        Chiefdom chiefdomWithDistrict = buildChiefdom(20L, 200L);
        when(chiefdomRepository.findAllById(List.of(10L, 20L)))
                .thenReturn(List.of(chiefdomWithoutDistrict, chiefdomWithDistrict));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertEquals(List.of(200L), scope.getDistrictIds());
    }

    @Test
    void isGeoScopedWithNoAccess_returnsTrueWhenAreaManagerHasNoChiefdoms() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of());

        assertTrue(geoScopeService.isGeoScopedWithNoAccess());
    }

    @Test
    void isGeoScopedWithNoAccess_returnsTrueWhenDivisionalManagerHasNoDistricts() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of());

        assertTrue(geoScopeService.isGeoScopedWithNoAccess());
    }

    @Test
    void isGeoScopedWithNoAccess_returnsFalseWhenUnrestricted() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        assertFalse(geoScopeService.isGeoScopedWithNoAccess());
    }

    @Test
    void applyHealthFacilityListScope_doesNothingForUnrestrictedUser() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        SearchRequestDTO request = new SearchRequestDTO();
        request.setChiefdomIds(List.of(10L));
        request.setDistrictIds(List.of(100L));

        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(10L), request.getChiefdomIds());
        assertEquals(List.of(100L), request.getDistrictIds());
    }

    @Test
    void applyHealthFacilityListScope_setsSentinelIdsWhenAreaManagerHasNoAccess() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of());

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(-1L), request.getDistrictIds());
        assertEquals(List.of(-1L), request.getChiefdomIds());
    }

    @Test
    void applyHealthFacilityListScope_setsSentinelIdsWhenDivisionalManagerHasNoAccess() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of());

        SearchRequestDTO request = new SearchRequestDTO();
        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(-1L), request.getDistrictIds());
        assertEquals(List.of(-1L), request.getChiefdomIds());
    }

    @Test
    void applyHealthFacilityListScope_mergesRequestedChiefdomFilterForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom10 = buildChiefdom(10L, 100L);
        Chiefdom chiefdom20 = buildChiefdom(20L, 200L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L, 20L));
        when(chiefdomRepository.findAllById(List.of(10L, 20L)))
                .thenReturn(List.of(chiefdom10, chiefdom20));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setChiefdomIds(List.of(10L));

        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(10L), request.getChiefdomIds());
    }

    @Test
    void applyHealthFacilityListScope_mergesDistrictFilterForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setDistrictIds(List.of(100L));

        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(100L), request.getDistrictIds());
    }

    @Test
    void applyHealthFacilityListScope_rejectsOutOfScopeDistrictForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setDistrictIds(List.of(999L));

        assertThrows(ForbiddenException.class, () -> geoScopeService.applyHealthFacilityListScope(request));
    }

    @Test
    void applyHealthFacilityListScope_filtersChiefdomsForDivisionalManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        Chiefdom chiefdom10 = buildChiefdom(10L, 100L);
        Chiefdom chiefdom20 = buildChiefdom(20L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));
        when(chiefdomRepository.findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(1L, List.of(100L)))
                .thenReturn(List.of(chiefdom10, chiefdom20));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setCountryId(1L);
        request.setChiefdomIds(List.of(10L));

        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(100L), request.getDistrictIds());
        assertEquals(List.of(10L), request.getChiefdomIds());
    }

    @Test
    void applyHealthFacilityListScope_rejectsOutOfScopeDistrictForDivisionalManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setDistrictIds(List.of(200L));

        assertThrows(ForbiddenException.class, () -> geoScopeService.applyHealthFacilityListScope(request));
    }

    @Test
    void applyHealthFacilityListScope_rejectsChiefdomFilterWhenCountryMissingForDivisionalManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setChiefdomIds(List.of(10L));

        assertThrows(ForbiddenException.class, () -> geoScopeService.applyHealthFacilityListScope(request));
    }

    @Test
    void assertHealthFacilityAccessible_doesNothingWhenFacilityIsNull() {
        geoScopeService.assertHealthFacilityAccessible(null);
    }

    @Test
    void assertHealthFacilityAccessible_doesNothingForUnrestrictedUser() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setDistrict(buildDistrict(200L));

        geoScopeService.assertHealthFacilityAccessible(healthFacility);
    }

    @Test
    void assertHealthFacilityAccessible_throwsWhenAreaManagerHasNoAccess() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of());

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setChiefdom(buildChiefdom(10L, 100L));

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertHealthFacilityAccessible(healthFacility));
    }

    @Test
    void assertHealthFacilityAccessible_allowsInScopeDivisionalManagerFacility() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setDistrict(buildDistrict(100L));

        geoScopeService.assertHealthFacilityAccessible(healthFacility);
    }

    @Test
    void assertHealthFacilityAccessible_allowsInScopeHeadOfficeFacility() {
        UserContextDTO user = userWithRole(Constants.ROLE_HO);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setDistrict(buildDistrict(100L));

        geoScopeService.assertHealthFacilityAccessible(healthFacility);
    }

    @Test
    void assertHealthFacilityAccessible_throwsWhenAreaManagerChiefdomIsNull() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        HealthFacility healthFacility = new HealthFacility();

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertHealthFacilityAccessible(healthFacility));
    }

    @Test
    void assertDistrictAndChiefdomAccessible_allowsInScopeDivisionalManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        geoScopeService.assertDistrictAndChiefdomAccessible(100L, null);
    }

    @Test
    void assertDistrictAndChiefdomAccessible_throwsWhenDivisionalManagerDistrictIsNull() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertDistrictAndChiefdomAccessible(null, 10L));
    }

    @Test
    void assertDistrictAndChiefdomAccessible_throwsWhenAreaManagerHasNoAccess() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of());

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertDistrictAndChiefdomAccessible(100L, 10L));
    }

    @Test
    void assertDistrictAndChiefdomAccessible_doesNothingForUnrestrictedUser() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        geoScopeService.assertDistrictAndChiefdomAccessible(999L, 999L);
    }

    @Test
    void assertDistrictAndChiefdomAccessible_rejectsOutOfScopeAreaManagerChiefdom() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertDistrictAndChiefdomAccessible(100L, 99L));
    }

    @Test
    void findChiefdomIdsInDistricts_returnsEmptyWhenDistrictsOrCountryMissing() throws Exception {
        Method method = GeoScopeServiceImpl.class.getDeclaredMethod(
                "findChiefdomIdsInDistricts", List.class, Long.class);
        method.setAccessible(true);

        assertEquals(List.of(), method.invoke(geoScopeService, null, 1L));
        assertEquals(List.of(), method.invoke(geoScopeService, List.of(), 1L));
        assertEquals(List.of(), method.invoke(geoScopeService, List.of(100L), null));
    }

    @Test
    void applyHealthFacilityListScope_skipsDistrictMergeWhenDistrictIdsEmptyForAreaManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(List.of(chiefdom));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setDistrictIds(List.of());

        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(10L), request.getChiefdomIds());
        assertEquals(List.of(), request.getDistrictIds());
    }

    @Test
    void applyHealthFacilityListScope_skipsChiefdomMergeWhenChiefdomIdsEmptyForDivisionalManager() {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L));

        SearchRequestDTO request = new SearchRequestDTO();
        request.setChiefdomIds(List.of());

        geoScopeService.applyHealthFacilityListScope(request);

        assertEquals(List.of(100L), request.getDistrictIds());
        assertEquals(List.of(), request.getChiefdomIds());
    }

    @Test
    void mergeFilterIds_returnsAllowedWhenRequestedIsEmpty() throws Exception {
        Method method = GeoScopeServiceImpl.class.getDeclaredMethod("mergeFilterIds", List.class, List.class);
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<Long> result = (List<Long>) method.invoke(geoScopeService, List.of(), List.of(10L, 20L));

        assertEquals(List.of(10L, 20L), result);
    }

    @Test
    void mergeFilterIds_throwsWhenAllowedIsNull() throws Exception {
        Method method = GeoScopeServiceImpl.class.getDeclaredMethod("mergeFilterIds", List.class, List.class);
        method.setAccessible(true);

        try {
            method.invoke(geoScopeService, List.of(10L), null);
            fail("Expected ForbiddenException");
        } catch (InvocationTargetException exception) {
            assertTrue(exception.getCause() instanceof ForbiddenException);
        }
    }

    @Test
    void deriveDistrictIdsFromChiefdoms_returnsEmptyWhenChiefdomIdsNull() throws Exception {
        Method method = GeoScopeServiceImpl.class.getDeclaredMethod(
                "deriveDistrictIdsFromChiefdoms", List.class);
        method.setAccessible(true);

        assertEquals(List.of(), method.invoke(geoScopeService, (Object) null));
    }

    @Test
    void findChiefdomIdsInDistricts_returnsChiefdomIdsFromRepository() throws Exception {
        Chiefdom chiefdom10 = buildChiefdom(10L, 100L);
        Chiefdom chiefdom20 = buildChiefdom(20L, 100L);
        Method method = GeoScopeServiceImpl.class.getDeclaredMethod(
                "findChiefdomIdsInDistricts", List.class, Long.class);
        method.setAccessible(true);
        when(chiefdomRepository.findByCountryIdAndDistrictIdInAndIsDeletedFalseAndIsActiveTrue(1L, List.of(100L)))
                .thenReturn(List.of(chiefdom10, chiefdom20));

        @SuppressWarnings("unchecked")
        List<Long> result = (List<Long>) method.invoke(geoScopeService, List.of(100L), 1L);

        assertEquals(List.of(10L, 20L), result);
    }

    /**
     * UHIS-3593: geoScopeLevel set here (not read anywhere else in this file) is what
     * GeoScopeResolver actually keys off now, instead of the role name - this is the one place
     * that has to know AREA_MANAGER/DIVISIONAL_MANAGER/HO still map to CHIEFDOM/DISTRICT/DISTRICT,
     * since production code (correctly) no longer does.
     */
    // ---- UHIS-3796: upazila and union checks for District-scoped users ----

    private void districtScopedUser(List<Long> districtIds) {
        UserContextDTO user = userWithRole(Constants.ROLE_DIVISIONAL_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(districtIds);
    }

    private static Village village(Long id, Long districtId, Long chiefdomId) {
        Village village = new Village();
        village.setId(id);
        village.setDistrictId(districtId);
        village.setChiefdomId(chiefdomId);
        return village;
    }

    @Test
    void assertDistrictAndChiefdomAccessible_districtScoped_allowsUpazilaInAnAssignedDistrict() {
        districtScopedUser(List.of(100L));
        Chiefdom chiefdom = buildChiefdom(10L, 100L);
        when(chiefdomRepository.findById(10L)).thenReturn(java.util.Optional.of(chiefdom));

        geoScopeService.assertDistrictAndChiefdomAccessible(100L, 10L);
    }

    @Test
    void assertDistrictAndChiefdomAccessible_districtScoped_rejectsUpazilaOfAnotherDistrict() {
        districtScopedUser(List.of(100L));
        Chiefdom chiefdom = buildChiefdom(10L, 200L);
        when(chiefdomRepository.findById(10L)).thenReturn(java.util.Optional.of(chiefdom));

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertDistrictAndChiefdomAccessible(100L, 10L));
    }

    @Test
    void assertDistrictAndChiefdomAccessible_districtScoped_rejectsUnknownUpazila() {
        districtScopedUser(List.of(100L));
        when(chiefdomRepository.findById(10L)).thenReturn(java.util.Optional.empty());

        assertThrows(ForbiddenException.class,
                () -> geoScopeService.assertDistrictAndChiefdomAccessible(100L, 10L));
    }

    @Test
    void assertVillagesAccessible_districtScoped_allowsUnionsInAssignedDistricts() {
        districtScopedUser(List.of(100L, 300L));
        List<Village> villages = List.of(village(1L, 100L, 10L), village(2L, 300L, 30L));
        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true)).thenReturn(villages);

        geoScopeService.assertVillagesAccessible(List.of(1L, 2L));
    }

    @Test
    void assertVillagesAccessible_districtScoped_rejectsAUnionOfAnotherDistrict() {
        districtScopedUser(List.of(100L));
        List<Village> villages = List.of(village(1L, 100L, 10L), village(2L, 200L, 20L));
        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L, 2L), false, true)).thenReturn(villages);

        assertThrows(ForbiddenException.class, () -> geoScopeService.assertVillagesAccessible(List.of(1L, 2L)));
    }

    @Test
    void assertVillagesAccessible_chiefdomScoped_checksTheUnionsUpazila() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userChiefdomRepository.findChiefdomIdsByUserId(1L)).thenReturn(List.of(10L));
        List<Chiefdom> chiefdoms = List.of(buildChiefdom(10L, 100L));
        when(chiefdomRepository.findAllById(List.of(10L))).thenReturn(chiefdoms);
        // same district, different upazila
        List<Village> villages = List.of(village(1L, 100L, 11L));
        when(villageRepository.findByIdInAndIsDeletedAndIsActive(List.of(1L), false, true)).thenReturn(villages);

        assertThrows(ForbiddenException.class, () -> geoScopeService.assertVillagesAccessible(List.of(1L)));
    }

    @Test
    void assertVillagesAccessible_unrestrictedUserOrNoIds_readsNothing() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        geoScopeService.assertVillagesAccessible(List.of(1L));
        geoScopeService.assertVillagesAccessible(null);
        geoScopeService.assertVillagesAccessible(List.of());

        Mockito.verifyNoInteractions(villageRepository);
    }

    private UserContextDTO userWithRole(String roleName) {
        return userWithRoleAtLevel(roleName, geoScopeLevelFor(roleName));
    }

    private UserContextDTO userWithRoleAtLevel(String roleName, String geoScopeLevel) {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        role.setGeoScopeLevel(geoScopeLevel);
        user.setRoles(List.of(role));
        return user;
    }

    private String geoScopeLevelFor(String roleName) {
        if (Constants.ROLE_AREA_MANAGER.equals(roleName)) {
            return GeoScopeResolver.LEVEL_CHIEFDOM;
        }
        if (Constants.ROLE_DIVISIONAL_MANAGER.equals(roleName) || Constants.ROLE_HO.equals(roleName)
                || Constants.ROLE_TECHNICAL_TELECOUNSELOR.equals(roleName)
                || Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR.equals(roleName)) {
            return GeoScopeResolver.LEVEL_DISTRICT;
        }
        return null;
    }

    private Chiefdom buildChiefdom(Long id, Long districtId) {
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(id);
        chiefdom.setDistrictId(districtId);
        return chiefdom;
    }

    private District buildDistrict(Long id) {
        District district = new District();
        district.setId(id);
        return district;
    }

    // ---- UHIS-3796: currentUserHasRole (Area Manager region-upload block) ----

    @Test
    void currentUserHasRole_trueWhenTheTokenHoldsTheRole() {
        UserContextDTO user = userWithRole(Constants.ROLE_AREA_MANAGER);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        assertTrue(geoScopeService.currentUserHasRole(Constants.ROLE_AREA_MANAGER));
    }

    @Test
    void currentUserHasRole_trueWhenOnlyTheDatabaseHoldsTheRole() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userRepository.existsByIdAndRoles_NameAndIsDeletedFalseAndIsActiveTrue(1L, Constants.ROLE_AREA_MANAGER))
                .thenReturn(true);

        assertTrue(geoScopeService.currentUserHasRole(Constants.ROLE_AREA_MANAGER));
    }

    @Test
    void currentUserHasRole_falseWhenNeitherHoldsTheRole() {
        UserContextDTO user = userWithRole(Constants.ROLE_SUPER_ADMIN);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);

        assertFalse(geoScopeService.currentUserHasRole(Constants.ROLE_AREA_MANAGER));
    }

    @Test
    void currentUserHasRole_falseForAnAnonymousCaller() {
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(null);

        assertFalse(geoScopeService.currentUserHasRole(Constants.ROLE_AREA_MANAGER));
    }
}
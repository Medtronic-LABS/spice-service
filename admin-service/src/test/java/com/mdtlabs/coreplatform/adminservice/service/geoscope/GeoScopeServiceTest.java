package com.mdtlabs.coreplatform.adminservice.service.geoscope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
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
import com.mdtlabs.coreplatform.adminservice.repository.UserChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserDistrictRepository;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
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
    private ChiefdomRepository chiefdomRepository;

    private MockedStatic<UserContextHolder> userContextHolderMock;

    @BeforeEach
    void setUp() {
        userContextHolderMock = Mockito.mockStatic(UserContextHolder.class);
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
        assertEquals(GeoScope.ScopeType.AREA_MANAGER, scope.getScopeType());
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
        assertEquals(GeoScope.ScopeType.DIVISIONAL_MANAGER, scope.getScopeType());
        assertEquals(List.of(100L, 200L), scope.getDistrictIds());
    }

    @Test
    void resolveForCurrentUser_returnsHeadOfficeScopeFromUserDistrict() {
        UserContextDTO user = userWithRole(Constants.ROLE_HO);
        userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(user);
        when(userDistrictRepository.findDistrictIdsByUserId(1L)).thenReturn(List.of(100L, 200L));

        GeoScope scope = geoScopeService.resolveForCurrentUser();

        assertTrue(scope.isGeoScoped());
        assertEquals(GeoScope.ScopeType.HEAD_OFFICE, scope.getScopeType());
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

    private UserContextDTO userWithRole(String roleName) {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        user.setRoles(List.of(role));
        return user;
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
}

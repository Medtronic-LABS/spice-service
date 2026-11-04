package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cache behaviour of {@link CommunityChiefdomVillageResolver}: hits, tenant/chiefdom isolation, expiry, that
 * failures and empty results are never cached, and that the Dashboard and My Patient entry points share it.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommunityChiefdomVillageResolverCacheTest {

    private static final long TTL_MILLIS = 300_000L;

    private final AtomicLong clock = new AtomicLong(1_000_000L);

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    private CommunityChiefdomVillageResolver resolver;

    /** When set, the facility lookup waits on it, holding the first caller so concurrent callers pile up. */
    private volatile CountDownLatch facilityGate;

    @BeforeEach
    void setUp() {
        resolver = new CommunityChiefdomVillageResolver(adminServiceApiInterface, TTL_MILLIS, 100, clock::get);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @Test
    void firstRequestCallsAdminServiceOncePerLookupAndRepeatsWithinTheTtlCallNothing() {
        stubFacility(42L, 7L);
        stubVillages(7L, 11L, 22L);

        VillageScope first = resolver.resolveVillageScope(42L);
        verifyCalls(42L, 7L, 1, 1);
        VillageScope repeated = resolver.resolveVillageScope(42L);
        clock.addAndGet(TTL_MILLIS - 1);
        VillageScope stillFresh = resolver.resolveVillageScope(42L);

        Assertions.assertEquals(List.of(11L, 22L), first.villageIds());
        Assertions.assertEquals(first, repeated);
        Assertions.assertEquals(first, stillFresh);
        verifyCalls(42L, 7L, 1, 1);
    }

    @Test
    void anExpiredEntryTriggersAFreshLookupOfBothFacilityAndVillages() {
        stubFacility(42L, 7L);
        stubVillages(7L, 11L);
        resolver.resolveVillageScope(42L);

        clock.addAndGet(TTL_MILLIS);
        stubVillages(7L, 11L, 33L);
        VillageScope refreshed = resolver.resolveVillageScope(42L);

        Assertions.assertEquals(List.of(11L, 33L), refreshed.villageIds());
        verifyCalls(42L, 7L, 2, 2);
    }

    @Test
    void aChiefdomReassignmentIsPickedUpAfterExpiryWithoutReusingTheOldChiefdomsVillages() {
        stubFacility(42L, 7L);
        stubVillages(7L, 11L);
        stubVillages(8L, 88L);
        Assertions.assertEquals(List.of(11L), resolver.resolveVillageScope(42L).villageIds());

        stubFacility(42L, 8L);
        Assertions.assertEquals(List.of(11L), resolver.resolveVillageScope(42L).villageIds(),
                "within the ttl the cached chiefdom is still served");
        clock.addAndGet(TTL_MILLIS);

        Assertions.assertEquals(List.of(88L), resolver.resolveVillageScope(42L).villageIds());
    }

    @Test
    void differentTenantsHaveSeparateEntriesEvenWhenTheyShareAChiefdom() {
        stubFacility(42L, 7L);
        stubFacility(43L, 7L);
        stubVillages(7L, 11L);

        resolver.resolveVillageScope(42L);
        resolver.resolveVillageScope(43L);
        resolver.resolveVillageScope(42L);
        resolver.resolveVillageScope(43L);

        verifyCalls(42L, 7L, 1, 2);
        verify(adminServiceApiInterface, times(1)).getHealthFacilitiy(nullable(String.class),
                nullable(Long.class), eq(43L));
    }

    @Test
    void differentChiefdomsNeverShareVillageLists() {
        stubFacility(42L, 7L);
        stubFacility(44L, 8L);
        stubVillages(7L, 11L, 12L);
        stubVillages(8L, 88L);

        Assertions.assertEquals(List.of(11L, 12L), resolver.resolveVillageScope(42L).villageIds());
        Assertions.assertEquals(List.of(88L), resolver.resolveVillageScope(44L).villageIds());
        Assertions.assertEquals(List.of(11L, 12L), resolver.resolveVillageScope(42L).villageIds());
        Assertions.assertEquals(List.of(88L), resolver.resolveVillageScope(44L).villageIds());

        verify(adminServiceApiInterface, times(1)).getVillageByDistrict(nullable(String.class),
                nullable(String.class), eq(Map.of(Constants.CHIEFDOM_ID, 7L)));
        verify(adminServiceApiInterface, times(1)).getVillageByDistrict(nullable(String.class),
                nullable(String.class), eq(Map.of(Constants.CHIEFDOM_ID, 8L)));
    }

    @Test
    void theDashboardAndMyPatientEntryPointsShareTheSameCacheEntries() {
        stubFacility(42L, 7L);
        stubVillages(7L, 11L, 22L);

        VillageScope dashboard = resolver.resolveVillageScope(42L);
        List<Long> myPatient = resolver.resolveVillageIds(42L);

        Assertions.assertEquals(dashboard.villageIds(), myPatient);
        verifyCalls(42L, 7L, 1, 1);
    }

    @Test
    void aFacilityFailureIsNotCachedAndTheNextRequestRetries() {
        RuntimeException failure = new RuntimeException("admin down");
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenThrow(failure);

        VillageScopeLookupException thrown = Assertions.assertThrows(VillageScopeLookupException.class,
                () -> resolver.resolveVillageScope(42L));
        Assertions.assertSame(failure, thrown.getCause());
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty(), "My Patient still fails closed");
        verify(adminServiceApiInterface, never()).getVillageByDistrict(nullable(String.class),
                nullable(String.class), any());

        stubFacility(42L, 7L);
        stubVillages(7L, 11L);
        VillageScope recovered = resolver.resolveVillageScope(42L);

        Assertions.assertTrue(recovered.resolved());
        Assertions.assertEquals(List.of(11L), recovered.villageIds());
        verify(adminServiceApiInterface, times(3)).getHealthFacilitiy(nullable(String.class),
                nullable(Long.class), eq(42L));
    }

    @Test
    void aVillageFailureIsNotCachedAsAnEmptyListAndTheNextRequestRetriesWithoutRefetchingTheFacility() {
        stubFacility(42L, 7L);
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L)))).thenThrow(new RuntimeException("admin down"));

        Assertions.assertThrows(VillageScopeLookupException.class, () -> resolver.resolveVillageScope(42L));

        stubVillages(7L, 11L);
        VillageScope recovered = resolver.resolveVillageScope(42L);

        Assertions.assertEquals(List.of(11L), recovered.villageIds());
        verifyCalls(42L, 7L, 1, 2);
        resolver.resolveVillageScope(42L);
        verifyCalls(42L, 7L, 1, 2);
    }

    @Test
    void aLegitimateEmptyVillageResultIsResolvedButNotCachedSoItIsReCheckedNextTime() {
        stubFacility(42L, 7L);
        stubVillages(7L);

        VillageScope empty = resolver.resolveVillageScope(42L);

        Assertions.assertTrue(empty.resolved());
        Assertions.assertTrue(empty.villageIds().isEmpty());

        stubVillages(7L, 11L);
        VillageScope later = resolver.resolveVillageScope(42L);
        Assertions.assertEquals(List.of(11L), later.villageIds());
        verifyCalls(42L, 7L, 1, 2);
    }

    @Test
    void anUnresolvedFacilityIsNotCached() {
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(null);

        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());
        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());
        verify(adminServiceApiInterface, times(2)).getHealthFacilitiy(nullable(String.class),
                nullable(Long.class), eq(42L));

        stubFacility(42L, 7L);
        stubVillages(7L, 11L);
        Assertions.assertTrue(resolver.resolveVillageScope(42L).resolved());
    }

    @Test
    void cachedVillageListsCannotBeModifiedByCallers() {
        stubFacility(42L, 7L);
        stubVillages(7L, 11L);
        List<Long> villageIds = resolver.resolveVillageScope(42L).villageIds();

        Assertions.assertThrows(UnsupportedOperationException.class, () -> villageIds.add(99L));
        Assertions.assertEquals(List.of(11L), resolver.resolveVillageScope(42L).villageIds());
    }

    @Test
    void aZeroTtlKeepsTheOldUncachedBehaviour() {
        CommunityChiefdomVillageResolver uncached =
                new CommunityChiefdomVillageResolver(adminServiceApiInterface, 0L, 100, clock::get);
        stubFacility(42L, 7L);
        stubVillages(7L, 11L);

        uncached.resolveVillageScope(42L);
        uncached.resolveVillageScope(42L);

        verifyCalls(42L, 7L, 2, 2);
    }

    @Test
    void concurrentRequestsForTheSameTenantCallAdminServiceOnlyOnce() throws Exception {
        CountDownLatch gate = new CountDownLatch(1);
        facilityGate = gate;
        stubFacility(42L, 7L);
        stubVillages(7L, 11L, 22L);
        // Static mocks are thread-bound, so the worker threads use the real thread-local user context.
        UserContextDTO user = new UserContextDTO();
        user.setAuthorization("token");
        user.setClient("mob");
        user.setTenantId(42L);
        int callers = 10;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch allCallersStarted = new CountDownLatch(callers);
        ExecutorService pool = Executors.newFixedThreadPool(callers);
        try {
            List<Future<VillageScope>> results = new ArrayList<>();
            for (int i = 0; i < callers; i++) {
                results.add(pool.submit(() -> {
                    UserContextHolder.setUserDto(user);
                    try {
                        start.await();
                        allCallersStarted.countDown();
                        return resolver.resolveVillageScope(42L);
                    } finally {
                        UserContextHolder.clear();
                    }
                }));
            }
            start.countDown();
            Assertions.assertTrue(allCallersStarted.await(10, TimeUnit.SECONDS));
            gate.countDown();
            for (Future<VillageScope> result : results) {
                Assertions.assertEquals(List.of(11L, 22L), result.get(10, TimeUnit.SECONDS).villageIds());
            }
        } finally {
            pool.shutdownNow();
        }

        verifyCalls(42L, 7L, 1, 1);
    }

    private void stubFacility(Long tenantId, Long chiefdomId) {
        HealthFacility facility = TestDataProvider.getHealthFacility();
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(chiefdomId);
        facility.setChiefdom(chiefdom);
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class),
                eq(tenantId))).thenAnswer(invocation -> {
                    CountDownLatch gate = facilityGate;
                    if (gate != null) {
                        Assertions.assertTrue(gate.await(10, TimeUnit.SECONDS));
                    }
                    return facility;
                });
    }

    private void stubVillages(Long chiefdomId, Long... villageIds) {
        List<VillageDTO> villages = new ArrayList<>();
        for (Long villageId : villageIds) {
            VillageDTO village = new VillageDTO();
            village.setId(villageId);
            villages.add(village);
        }
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, chiefdomId)))).thenReturn(villages);
    }

    private void verifyCalls(Long tenantId, Long chiefdomId, int facilityCalls, int villageCalls) {
        verify(adminServiceApiInterface, times(facilityCalls)).getHealthFacilitiy(nullable(String.class),
                nullable(Long.class), eq(tenantId));
        verify(adminServiceApiInterface, times(villageCalls)).getVillageByDistrict(nullable(String.class),
                nullable(String.class), eq(Map.of(Constants.CHIEFDOM_ID, chiefdomId)));
    }
}

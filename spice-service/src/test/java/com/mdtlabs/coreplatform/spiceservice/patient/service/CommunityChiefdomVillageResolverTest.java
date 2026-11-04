package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.RetryableException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunityChiefdomVillageResolverTest {

    private CommunityChiefdomVillageResolver resolver;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @BeforeEach
    void setUp() {
        // Caching is off here so these tests exercise the lookup rules; the cache has its own test class.
        resolver = new CommunityChiefdomVillageResolver(adminServiceApiInterface, 0L, 0, System::currentTimeMillis);
    }

    @Test
    void resolveVillageIdsReturnsEveryChiefdomVillage() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HealthFacility facility = facilityWithChiefdom(7L);
        VillageDTO first = TestDataProvider.getVillage();
        first.setId(11L);
        VillageDTO second = TestDataProvider.getVillage();
        second.setId(22L);
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(facility);
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L))))
                .thenReturn(List.of(first, second));

        List<Long> villageIds = resolver.resolveVillageIds(42L);

        Assertions.assertEquals(List.of(11L, 22L), villageIds);
        TestDataProvider.cleanUp();
    }

    @Test
    void missingTenantDoesNotLookUpAFacility() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        Assertions.assertTrue(resolver.resolveVillageIds(null).isEmpty());
        verify(adminServiceApiInterface, never()).getHealthFacilitiy(nullable(String.class), nullable(Long.class),
                nullable(Long.class));
        verify(adminServiceApiInterface, never()).getVillageByDistrict(nullable(String.class), nullable(String.class),
                any());
        TestDataProvider.cleanUp();
    }

    @Test
    void missingFacilityOrChiefdomDoesNotSearchVillages() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(null);
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());

        HealthFacility facility = facilityWithChiefdom(null);
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(facility);
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());

        facility.setChiefdom(null);
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());
        verify(adminServiceApiInterface, never()).getVillageByDistrict(nullable(String.class), nullable(String.class),
                any());
        TestDataProvider.cleanUp();
    }

    @Test
    void emptyOrNullVillageListFailsClosed() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HealthFacility facility = facilityWithChiefdom(7L);
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(facility);
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L))))
                .thenReturn(List.of());

        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());

        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L))))
                .thenReturn(null);
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());

        VillageDTO unnamed = new VillageDTO();
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L))))
                .thenReturn(List.of(unnamed));
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());
        TestDataProvider.cleanUp();
    }

    @Test
    void facilityLookupFailureDoesNotSearchVillages() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenThrow(new RuntimeException("admin down"));

        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());
        verify(adminServiceApiInterface, never()).getVillageByDistrict(nullable(String.class), nullable(String.class),
                any());
        TestDataProvider.cleanUp();
    }

    @Test
    void villageLookupFailureFailsClosed() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HealthFacility facility = facilityWithChiefdom(7L);
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(facility);
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L))))
                .thenThrow(new RuntimeException("admin down"));

        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());
        TestDataProvider.cleanUp();
    }

    @Test
    void scopeLookupReturnsAResolvedScopeWithEveryChiefdomVillage() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        stubFacility(facilityWithChiefdom(7L));
        stubVillages(List.of(village(11L), village(22L)));

        VillageScope scope = resolver.resolveVillageScope(42L);

        Assertions.assertTrue(scope.resolved());
        Assertions.assertEquals(List.of(11L, 22L), scope.villageIds());
        TestDataProvider.cleanUp();
    }

    @Test
    void scopeLookupWithAnEmptyVillageResultIsAResolvedEmptyScopeNotAnUnresolvedOne() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        stubFacility(facilityWithChiefdom(7L));
        stubVillages(List.of());

        VillageScope scope = resolver.resolveVillageScope(42L);

        Assertions.assertTrue(scope.resolved());
        Assertions.assertTrue(scope.villageIds().isEmpty());
        TestDataProvider.cleanUp();
    }

    @Test
    void scopeLookupReportsMissingTenantFacilityChiefdomOrVillageIdsAsUnresolved() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        Assertions.assertFalse(resolver.resolveVillageScope(null).resolved());

        stubFacility(null);
        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());

        HealthFacility noChiefdom = facilityWithChiefdom(7L);
        noChiefdom.setChiefdom(null);
        stubFacility(noChiefdom);
        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());

        stubFacility(facilityWithChiefdom(null));
        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());

        stubFacility(facilityWithChiefdom(7L));
        stubVillages(null);
        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());

        stubVillages(List.of(new VillageDTO()));
        Assertions.assertFalse(resolver.resolveVillageScope(42L).resolved());
        TestDataProvider.cleanUp();
    }

    @Test
    void facilityFeignFailureIsThrownWithTheOriginalCauseAndNeverSearchesVillages() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        RuntimeException failure = new RuntimeException("admin down");
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenThrow(failure);

        VillageScopeLookupException thrown = Assertions.assertThrows(VillageScopeLookupException.class,
                () -> resolver.resolveVillageScope(42L));

        Assertions.assertSame(failure, thrown.getCause());
        Assertions.assertTrue(thrown.getMessage().contains("getHealthFacilitiy"));
        Assertions.assertTrue(thrown.getMessage().contains("42"));
        verify(adminServiceApiInterface, never()).getVillageByDistrict(nullable(String.class), nullable(String.class),
                any());
        TestDataProvider.cleanUp();
    }

    @Test
    void facilityLookupTimeoutIsThrownAsALookupFailureNotAnEmptyScope() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        RetryableException timeout = new RetryableException(-1, "Read timed out executing POST /health-facility",
                Request.HttpMethod.POST, new SocketTimeoutException("Read timed out"), (Long) null, feignRequest());
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenThrow(timeout);

        VillageScopeLookupException thrown = Assertions.assertThrows(VillageScopeLookupException.class,
                () -> resolver.resolveVillageScope(42L));

        Assertions.assertSame(timeout, thrown.getCause());
        TestDataProvider.cleanUp();
    }

    @Test
    void villageFeignFailureIsThrownWithTheOriginalCauseAndTheChiefdomContext() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        stubFacility(facilityWithChiefdom(7L));
        RuntimeException failure = new RuntimeException("admin down");
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L)))).thenThrow(failure);

        VillageScopeLookupException thrown = Assertions.assertThrows(VillageScopeLookupException.class,
                () -> resolver.resolveVillageScope(42L));

        Assertions.assertSame(failure, thrown.getCause());
        Assertions.assertTrue(thrown.getMessage().contains("getVillageByDistrict"));
        Assertions.assertTrue(thrown.getMessage().contains("chiefdomId 7"));
        Assertions.assertTrue(thrown.getMessage().contains("tenantId 42"));
        TestDataProvider.cleanUp();
    }

    @Test
    void villageLookupHttpErrorIsThrownAsALookupFailureNotAnEmptyScope() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        stubFacility(facilityWithChiefdom(7L));
        FeignException httpError = new FeignException.InternalServerError("500 from admin-service",
                feignRequest(), new byte[0], Map.of());
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L)))).thenThrow(httpError);

        VillageScopeLookupException thrown = Assertions.assertThrows(VillageScopeLookupException.class,
                () -> resolver.resolveVillageScope(42L));

        Assertions.assertSame(httpError, thrown.getCause());
        TestDataProvider.cleanUp();
    }

    @Test
    void patientSearchVariantKeepsFailingClosedWithAnEmptyListOnALookupFailure() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        stubFacility(facilityWithChiefdom(7L));
        stubVillages(List.of());
        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L)))).thenThrow(new RuntimeException("admin down"));

        Assertions.assertTrue(resolver.resolveVillageIds(42L).isEmpty());
        TestDataProvider.cleanUp();
    }

    private void stubFacility(HealthFacility facility) {
        when(adminServiceApiInterface.getHealthFacilitiy(nullable(String.class), nullable(Long.class), eq(42L)))
                .thenReturn(facility);
    }

    private void stubVillages(List<VillageDTO> villages) {
        when(adminServiceApiInterface.getVillageByDistrict(nullable(String.class), nullable(String.class),
                eq(Map.of(Constants.CHIEFDOM_ID, 7L)))).thenReturn(villages);
    }

    private VillageDTO village(Long id) {
        VillageDTO village = TestDataProvider.getVillage();
        village.setId(id);
        return village;
    }

    private Request feignRequest() {
        return Request.create(Request.HttpMethod.POST, "http://admin-service/test", Map.of(), null,
                StandardCharsets.UTF_8, new RequestTemplate());
    }

    private HealthFacility facilityWithChiefdom(Long chiefdomId) {
        HealthFacility facility = TestDataProvider.getHealthFacility();
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(chiefdomId);
        facility.setChiefdom(chiefdom);
        return facility;
    }
}

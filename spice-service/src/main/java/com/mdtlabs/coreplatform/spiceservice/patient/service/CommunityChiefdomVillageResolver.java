package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Resolves the community village scope: the tenant's health facility, that facility's chiefdom, then
 * every village in the chiefdom.
 * <p>
 * Three outcomes are kept apart so a caller can never mistake an unknown scope for an empty one:
 * a resolved scope ({@link VillageScope#resolved(List)}, whose village list may genuinely be empty),
 * an unresolved scope ({@link VillageScope#unresolved()}, a successful lookup that found no usable
 * facility/chiefdom), and a failed admin-service call ({@link VillageScopeLookupException}).
 * </p>
 * <p>
 * Successful lookups are cached for a short, configurable time so the Nurse Dashboard and My Patient do not
 * call admin-service on every request. Two bounded in-process caches share this one resolver:
 * tenant id -> chiefdom id (the facility lookup), and tenant id + chiefdom id -> village ids. Only a
 * resolved chiefdom and a non-empty village list are stored; a failed call, an unresolved scope and an empty
 * village list are never cached, so they are retried on the next request. A facility change or chiefdom
 * reassignment is picked up when the entry expires.
 * </p>
 */
@Component
public class CommunityChiefdomVillageResolver {

    /** Village cache key: the chiefdom's villages are cached per tenant, never shared across tenants. */
    private record VillageCacheKey(Long tenantId, Long chiefdomId) {
    }

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final ShortTtlCache<Long, Long> chiefdomByTenantCache;

    private final ShortTtlCache<VillageCacheKey, VillageScope> villagesByTenantAndChiefdomCache;

    @Autowired
    public CommunityChiefdomVillageResolver(AdminServiceApiInterface adminServiceApiInterface,
            @Value("${app.community-village-scope-cache-ttl-seconds:300}") long cacheTtlSeconds,
            @Value("${app.community-village-scope-cache-max-entries:500}") int cacheMaxEntries) {
        this(adminServiceApiInterface, TimeUnit.SECONDS.toMillis(cacheTtlSeconds), cacheMaxEntries,
                System::currentTimeMillis);
    }

    CommunityChiefdomVillageResolver(AdminServiceApiInterface adminServiceApiInterface, long cacheTtlMillis,
            int cacheMaxEntries, LongSupplier clockMillis) {
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.chiefdomByTenantCache = new ShortTtlCache<>(cacheTtlMillis, cacheMaxEntries, clockMillis);
        this.villagesByTenantAndChiefdomCache = new ShortTtlCache<>(cacheTtlMillis, cacheMaxEntries, clockMillis);
    }

    /**
     * Patient-search variant: an empty list means "do not search" for both an unresolved scope and a failed
     * lookup, and the caller rejects it. Use {@link #resolveVillageScope(Long)} when the two must be told
     * apart.
     *
     * @param tenantId health-facility tenant id from the request
     * @return village ids for the facility chiefdom, or an empty list when the scope cannot be determined
     */
    public List<Long> resolveVillageIds(Long tenantId) {
        try {
            return resolveVillageScope(tenantId).villageIds();
        } catch (VillageScopeLookupException _) {
            // Already logged with its facility/chiefdom context where the lookup failed.
            return List.of();
        }
    }

    /**
     * @param tenantId health-facility tenant id from the request
     * @return the resolved scope (its village list may be empty when the chiefdom has no villages), or an
     * unresolved scope when the tenant, facility, chiefdom or village ids are missing
     * @throws VillageScopeLookupException when an admin-service call fails; the original exception is the cause
     */
    public VillageScope resolveVillageScope(Long tenantId) {
        if (Objects.isNull(tenantId)) {
            Logger.logWarn("Community patient scope was not resolved: tenantId is missing");
            return VillageScope.unresolved();
        }
        Long chiefdomId = chiefdomByTenantCache.getOrLoad(tenantId, () -> loadChiefdomId(tenantId),
                Objects::nonNull);
        if (Objects.isNull(chiefdomId)) {
            return VillageScope.unresolved();
        }
        return villagesByTenantAndChiefdomCache.getOrLoad(new VillageCacheKey(tenantId, chiefdomId),
                () -> loadVillageScope(tenantId, chiefdomId),
                scope -> scope.resolved() && !scope.villageIds().isEmpty());
    }

    /** @return the facility's chiefdom id, or null when the facility or chiefdom is missing (not cached) */
    private Long loadChiefdomId(Long tenantId) {
        HealthFacility healthFacility = loadFacility(tenantId);
        if (Objects.isNull(healthFacility) || Objects.isNull(healthFacility.getChiefdom())
                || Objects.isNull(healthFacility.getChiefdom().getId())) {
            Logger.logWarn("Community patient scope was not resolved: facility or chiefdom is missing for tenantId "
                    + tenantId);
            return null;
        }
        return healthFacility.getChiefdom().getId();
    }

    private VillageScope loadVillageScope(Long tenantId, Long chiefdomId) {
        List<VillageDTO> villages = loadVillages(tenantId, chiefdomId);
        if (Objects.isNull(villages)) {
            Logger.logWarn("Community patient scope was not resolved: no village response for chiefdomId "
                    + chiefdomId);
            return VillageScope.unresolved();
        }
        if (villages.isEmpty()) {
            Logger.logWarn("Community patient scope has no villages for chiefdomId " + chiefdomId);
            return VillageScope.resolved(List.of());
        }
        List<Long> villageIds = villages.stream().map(VillageDTO::getId).filter(Objects::nonNull).toList();
        if (villageIds.isEmpty()) {
            Logger.logWarn("Community patient scope was not resolved: village ids are missing for chiefdomId "
                    + chiefdomId);
            return VillageScope.unresolved();
        }
        return VillageScope.resolved(villageIds);
    }

    private HealthFacility loadFacility(Long tenantId) {
        try {
            return adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), CommonUtil.getTenantId(),
                    tenantId);
        } catch (RuntimeException exception) {
            String message = "Community patient scope lookup failed: admin-service getHealthFacilitiy for tenantId "
                    + tenantId;
            Logger.logError(message, exception);
            throw new VillageScopeLookupException(message, exception);
        }
    }

    private List<VillageDTO> loadVillages(Long tenantId, Long chiefdomId) {
        try {
            return adminServiceApiInterface.getVillageByDistrict(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                    Map.of(Constants.CHIEFDOM_ID, chiefdomId));
        } catch (RuntimeException exception) {
            String message = "Community patient scope lookup failed: admin-service getVillageByDistrict for "
                    + "chiefdomId " + chiefdomId + " (tenantId " + tenantId + ")";
            Logger.logError(message, exception);
            throw new VillageScopeLookupException(message, exception);
        }
    }
}

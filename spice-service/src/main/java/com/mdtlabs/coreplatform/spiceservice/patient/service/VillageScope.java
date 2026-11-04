package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.List;

/**
 * Outcome of a successful community village-scope lookup.
 * <ul>
 *   <li>{@link #resolved(List)}: the facility and chiefdom were found. The village list may be empty when
 *   the chiefdom genuinely has no villages, which is a real "no patients" scope.</li>
 *   <li>{@link #unresolved()}: the tenant, facility, chiefdom or village ids are missing, so the
 *   patient population cannot be determined.</li>
 * </ul>
 * A failed dependency call is not represented here; it is reported as {@link VillageScopeLookupException}.
 *
 * @param resolved   whether the scope was determined
 * @param villageIds the chiefdom's village ids; empty when unresolved or when the chiefdom has none
 */
public record VillageScope(boolean resolved, List<Long> villageIds) {

    public static VillageScope resolved(List<Long> villageIds) {
        return new VillageScope(true, List.copyOf(villageIds));
    }

    public static VillageScope unresolved() {
        return new VillageScope(false, List.of());
    }
}

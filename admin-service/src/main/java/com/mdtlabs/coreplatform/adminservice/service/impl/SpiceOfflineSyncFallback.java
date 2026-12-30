package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceMemberLookupResponse.Member;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceOfflineSyncRepository;
import com.mdtlabs.coreplatform.adminservice.util.SpiceFhirLookup;

/**
 * <p>
 * Finds the UHIS Patient of the SPICE patients whose member carries no {@code base-entity-id}: people the migration created
 * through community screening, where the SPICE id went only into the offline-sync record's {@code reference_id}. The record
 * names the member, and FHIR says whether that member can be used. Read only: no FHIR resource and no table is changed, and the
 * link itself is decided and stored by the same rules as any other match.
 * </p>
 * <p>
 * Off until the migration devices are configured: without them a phone's local id could be taken for a SPICE id.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
@Component
public class SpiceOfflineSyncFallback {

    /**
     * @param results              what came of each id asked for
     * @param patientsBySpiceId    the one Patient of each {@code OFFLINE_SYNC_MATCH}
     * @param nationalIdsByPatient those Patients' national ids, for the existing national id check
     */
    public record Result(Map<String, SpicePatientLookupResult> results, Map<String, Set<String>> patientsBySpiceId,
            Map<String, Set<String>> nationalIdsByPatient) {
    }

    private final SpiceOfflineSyncRepository offlineSync;
    private final SpiceFhirLookup fhir;
    private final Set<String> migrationDeviceIds;
    private final int lookupBatchSize;

    /** @param migrationDeviceIds the configured device ids (comma-separated); blank turns the fallback off */
    public SpiceOfflineSyncFallback(SpiceOfflineSyncRepository offlineSync, SpiceFhirLookup fhir,
            @Value(SimpleAppSpiceLinkConstants.PROP_MIGRATION_DEVICE_IDS) String migrationDeviceIds,
            @Value(SimpleAppSpiceLinkConstants.PROP_LOOKUP_BATCH_SIZE) int lookupBatchSize) {
        this.offlineSync = offlineSync;
        this.fhir = fhir;
        this.migrationDeviceIds = Arrays.stream(migrationDeviceIds.split(SimpleAppSpiceLinkConstants.LIST_SEPARATOR)).map(String::trim)
                .filter(id -> !id.isEmpty()).collect(Collectors.toCollection(LinkedHashSet::new));
        this.lookupBatchSize = lookupBatchSize;
    }

    /**
     * @param spiceIds  SPICE patient ids for which FHIR has no Patient
     * @param carriedBy the members that carry an id as {@code base-entity-id} although no Patient links to them
     */
    public Result resolve(int partitionId, Collection<String> spiceIds, Map<String, Set<String>> carriedBy) {
        Map<String, SpicePatientLookupResult> results = new HashMap<>();
        if (migrationDeviceIds.isEmpty()) {
            spiceIds.forEach(id -> results.put(id, SpicePatientLookupResult.OFFLINE_SYNC_DISABLED));
            return new Result(results, Map.of(), Map.of());
        }
        Map<String, Set<String>> recorded = offlineSync.membersOf(spiceIds, migrationDeviceIds, lookupBatchSize);
        reportUnrecorded(spiceIds.stream().filter(id -> !recorded.containsKey(id)).toList(), results);

        Map<String, String> memberOf = new HashMap<>();
        recorded.forEach((id, members) -> {
            if (members.isEmpty()) {
                results.put(id, SpicePatientLookupResult.OFFLINE_SYNC_MEMBER_ID_MISSING);
            } else if (members.size() > 1 || !members.containsAll(carriedBy.getOrDefault(id, Set.of()))) {
                results.put(id, SpicePatientLookupResult.OFFLINE_SYNC_AMBIGUOUS);
            } else {
                memberOf.put(id, members.iterator().next());
            }
        });

        SpiceFhirLookup.Members found = fhir.membersById(partitionId, memberOf.values());
        Map<String, Set<String>> patients = new HashMap<>();
        memberOf.forEach((id, memberId) -> {
            Member member = found.byId().get(memberId);
            SpicePatientLookupResult result = check(id, member);
            results.put(id, result);
            if (result == SpicePatientLookupResult.OFFLINE_SYNC_MATCH) {
                patients.put(id, member.patientIds());
            }
        });
        return new Result(results, patients, found.nationalIdsByPatient());
    }

    /** Tells an id that only other devices used apart from one nobody used. */
    private void reportUnrecorded(List<String> ids, Map<String, SpicePatientLookupResult> results) {
        Set<String> fromOtherDevices = offlineSync.idsFromOtherDevices(ids, migrationDeviceIds, lookupBatchSize);
        ids.forEach(id -> results.put(id, fromOtherDevices.contains(id) ? SpicePatientLookupResult.OFFLINE_SYNC_DEVICE_NOT_ALLOWED
                : SpicePatientLookupResult.OFFLINE_SYNC_NOT_FOUND));
    }

    private static SpicePatientLookupResult check(String spiceId, Member member) {
        if (member == null) {
            return SpicePatientLookupResult.MEMBER_NOT_FOUND;
        }
        if (!member.active()) {
            return SpicePatientLookupResult.MEMBER_INACTIVE;
        }
        if (member.baseEntityIds() != null && !member.baseEntityIds().stream().allMatch(spiceId::equals)) {
            return SpicePatientLookupResult.MEMBER_ID_CONFLICT;
        }
        if (member.patientIds() == null || member.patientIds().isEmpty()) {
            return SpicePatientLookupResult.MEMBER_WITHOUT_PATIENT;
        }
        return member.patientIds().size() > 1 ? SpicePatientLookupResult.MEMBER_WITH_SEVERAL_PATIENTS
                : SpicePatientLookupResult.OFFLINE_SYNC_MATCH;
    }
}

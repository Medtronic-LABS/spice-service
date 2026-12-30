package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SpiceLinkConflictException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceLinkRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceLinkRepository.ActiveLink;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceLinkServiceImpl.PatientLine;
import com.mdtlabs.coreplatform.adminservice.service.impl.SpiceLinkResolver.Decision;
import com.mdtlabs.coreplatform.adminservice.service.impl.SpiceLinkResolver.Row;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.util.SpiceFhirLookup;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Matches one district's SPICE patients against fhir-server and, unless the upload is a dry run, stores each result in the
 * patient identity map. A match is written CANDIDATE (SimpleApp id = the SPICE legacy FHIR id) and validated at once; a refusal
 * becomes INVALID / CONFLICT. Nothing here calls simple-app-service.
 * </p>
 * <p>
 * The identity map is read before anything is decided, in batches of {@code lookup-batch-size} ids per query (not one query
 * per record); the writes stay one per record, because each has its own conflict handling and validation transaction. The
 * outbox rows parked on the linked patients are released after the records, {@code lookup-batch-size} patients per statement
 * (not one scan of the BLOCKED rows per record).
 * </p>
 * <p>
 * A SPICE patient for whom FHIR has no Patient by {@code base-entity-id} is looked for once more, in the migration's offline-sync
 * records ({@link SpiceOfflineSyncFallback}). A Patient found there goes through the same decision, conflict checks and storage
 * as any other; a record FHIR already answered is never looked for there.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Component
public class SpicePatientLinkProcessor {

    /** The UHIS Patients of an upload's SPICE ids, and per id how they were found (or why not). */
    private record Found(Map<String, Set<String>> patients, Map<String, Set<String>> nationalIds, Map<String, SpicePatientLookupResult> results) {
    }

    private final SpiceFhirLookup fhir;
    private final SpiceOfflineSyncFallback offlineSync;
    private final SimpleAppSpiceLinkRepository links;
    private final SimpleAppAuditLogger audit;
    private final int lookupBatchSize;
    private final SpiceLinkResolver resolver = new SpiceLinkResolver();
    /** Outcomes after which the patient has an active mapping, so the outbox rows parked on it are released. */
    private static final Set<String> MAPPED = Set.of(SimpleAppSpiceLinkConstants.OUTCOME_LINKED,
            SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED);

    public SpicePatientLinkProcessor(SpiceFhirLookup fhir, SpiceOfflineSyncFallback offlineSync, SimpleAppSpiceLinkRepository links,
            SimpleAppAuditLogger audit, @Value(SimpleAppSpiceLinkConstants.PROP_LOOKUP_BATCH_SIZE) int lookupBatchSize) {
        this.fhir = fhir;
        this.offlineSync = offlineSync;
        this.links = links;
        this.audit = audit;
        this.lookupBatchSize = lookupBatchSize;
    }

    /**
     * Matches {@code lines} and returns the upload report. The district name is filled in by the caller.
     *
     * @param dryRun when true, nothing is written and {@code released_rows} is null
     */
    public SimpleAppSpiceUploadResponse link(int partitionId, boolean dryRun, String actor, List<PatientLine> lines) {
        List<Row> rows = lines.stream().map(SpicePatientLinkProcessor::row).toList();
        Found found = findPatients(partitionId, rows);
        Map<String, ActiveLink> activeByPatient = links.activeByPatients(matchedPatients(found.patients()), lookupBatchSize);
        Map<String, ActiveLink> activeByLegacyId = links.activeByLegacyOrSimpleApp(legacyIds(rows), lookupBatchSize);
        SpiceLinkResolver.Lookups lookups = new SpiceLinkResolver.Lookups(found.patients(), found.nationalIds(), found.results(),
                reference -> Optional.ofNullable(activeByPatient.get(reference)),
                legacyId -> Optional.ofNullable(activeByLegacyId.get(legacyId)));
        List<SimpleAppSpiceUploadResponse.Line> reported = new ArrayList<>(rows.size());
        List<String> mapped = new ArrayList<>();
        try {
            for (Decision decision : resolver.resolve(rows, lookups)) {
                SimpleAppSpiceUploadResponse.Line line = dryRun ? line(decision, decision.outcome(), decision.reason(), null)
                        : store(partitionId, decision);
                reported.add(line.withLookup(lookupOf(decision.row(), found.results())));
                if (!dryRun && MAPPED.contains(line.outcome()) && decision.uhisPatientId() != null) {
                    mapped.add(SimpleAppSpiceLinkConstants.PATIENT_REFERENCE_PREFIX + decision.uhisPatientId());
                }
            }
        } catch (RuntimeException e) {
            releaseQuietly(mapped);
            throw e;
        }
        links.requeueParkedOn(mapped, lookupBatchSize);
        Integer released = dryRun ? null : releaseAndAudit(partitionId, actor, reported);
        return report(partitionId, dryRun, reported, released);
    }

    /** FHIR first; the offline-sync records only for the SPICE patients FHIR has no Patient for. */
    private Found findPatients(int partitionId, List<Row> rows) {
        List<String> markers = rows.stream().filter(row -> row.patientId() != null && !SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(row.outcome()))
                .map(row -> String.valueOf(row.patientId())).toList();
        SpiceFhirLookup.PatientMatches matches = fhir.patientsByBaseEntityId(partitionId, markers);
        Map<String, Set<String>> patients = new HashMap<>(matches.patientsByMarker());
        Map<String, Set<String>> nationalIds = new HashMap<>(matches.nationalIdsByPatient());
        Map<String, SpicePatientLookupResult> results = new HashMap<>();
        patients.forEach((marker, ids) -> results.put(marker, ids.size() == 1 ? SpicePatientLookupResult.FHIR_MATCH
                : SpicePatientLookupResult.FHIR_MULTIPLE_MATCHES));
        List<String> unmatched = rows.stream().filter(SpiceLinkResolver::isCandidate).map(row -> String.valueOf(row.patientId()))
                .filter(marker -> patients.getOrDefault(marker, Set.of()).isEmpty()).distinct().toList();
        if (!unmatched.isEmpty()) {
            SpiceOfflineSyncFallback.Result fallback = offlineSync.resolve(partitionId, unmatched, matches.membersByMarker());
            patients.putAll(fallback.patientsBySpiceId());
            fallback.nationalIdsByPatient().forEach(nationalIds::putIfAbsent);
            results.putAll(fallback.results());
        }
        return new Found(patients, nationalIds, results);
    }

    private static String lookupOf(Row row, Map<String, SpicePatientLookupResult> results) {
        SpicePatientLookupResult result = SpiceLinkResolver.isCandidate(row) ? results.get(String.valueOf(row.patientId())) : null;
        return result == null ? null : result.name();
    }

    /**
     * The upload failed part-way: the patients validated so far are released anyway (their mappings are committed); a failure
     * here must not hide the original one. A re-upload releases them too ({@code ALREADY_LINKED}).
     */
    private void releaseQuietly(List<String> mapped) {
        try {
            links.requeueParkedOn(mapped, lookupBatchSize);
        } catch (RuntimeException _) {
            Logger.logError("A SPICE patient upload failed part-way, and releasing the outbox rows of the patients linked so far failed");
        }
    }

    /** {@code Patient/<id>} of every UHIS patient a record matches alone: the only patients whose mapping is read. */
    private static List<String> matchedPatients(Map<String, Set<String>> patientsByMarker) {
        return patientsByMarker.values().stream().filter(patients -> patients.size() == 1)
                .map(patients -> SimpleAppSpiceLinkConstants.PATIENT_REFERENCE_PREFIX + patients.iterator().next()).toList();
    }

    /** The trimmed SPICE legacy ids of the records still to be decided. */
    private static List<String> legacyIds(List<Row> rows) {
        return rows.stream().filter(row -> !SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(row.outcome()))
                .map(Row::spiceLegacyFhirId).filter(Objects::nonNull).map(String::trim).filter(id -> !id.isEmpty()).toList();
    }

    private SimpleAppSpiceUploadResponse.Line store(int partitionId, Decision decision) {
        String legacyId = decision.row().spiceLegacyFhirId() == null ? null : decision.row().spiceLegacyFhirId().trim();
        String reference = decision.uhisPatientId() == null ? null : SimpleAppSpiceLinkConstants.PATIENT_REFERENCE_PREFIX + decision.uhisPatientId();
        if (SimpleAppSpiceLinkConstants.OUTCOME_LINKED.equals(decision.outcome())) {
            return storeLinked(partitionId, decision, legacyId, reference);
        }
        if (SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED.equals(decision.outcome())) {
            links.supersedeOpen(partitionId, legacyId);
            return line(decision, decision.outcome(), decision.reason(), null);
        }
        if (SimpleAppSpiceLinkConstants.STORED_INVALID_OUTCOMES.contains(decision.outcome())) {
            long mappingId = links.saveLine(partitionId, legacyId, reference, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID,
                    decision.outcome(), clip(decision.reason()));
            return line(decision, decision.outcome(), decision.reason(), mappingId);
        }
        return line(decision, decision.outcome(), decision.reason(), null);
    }

    private SimpleAppSpiceUploadResponse.Line storeLinked(int partitionId, Decision decision, String legacyId, String reference) {
        long mappingId;
        try {
            mappingId = links.saveLine(partitionId, legacyId, reference, legacyId, SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE, null, null);
        } catch (DuplicateKeyException _) {
            String reason = "a candidate mapping of this patient to this SimpleApp id already exists";
            return line(decision, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, reason, links.saveLine(partitionId, legacyId, reference, null,
                    SimpleAppSpiceLinkConstants.OUTCOME_INVALID, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, reason));
        }
        try {
            links.validate(mappingId);
            return line(decision, SimpleAppSpiceLinkConstants.OUTCOME_LINKED, decision.reason(), mappingId);
        } catch (SpiceLinkConflictException | DuplicateKeyException _) {
            String reason = "the identity rules refused the mapping";
            links.markInvalid(mappingId, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, reason);
            return line(decision, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, reason, mappingId);
        }
    }

    /** Releases the parked rows of the district's SPICE_PUSH_FAILED patients (the worker then excludes them) and audits the upload. */
    private int releaseAndAudit(int partitionId, String actor, List<SimpleAppSpiceUploadResponse.Line> lines) {
        int released = links.requeueParkedOn(links.pushFailedPatientsOf(partitionId), lookupBatchSize);
        audit.spiceLinkLoaded(partitionId, actor, lines.size(),
                count(lines, SimpleAppSpiceLinkConstants.OUTCOME_LINKED),
                lines.stream().filter(line -> SimpleAppSpiceLinkConstants.STORED_INVALID_OUTCOMES.contains(line.outcome())).count(), released);
        return released;
    }

    private static SimpleAppSpiceUploadResponse report(int partitionId, boolean dryRun, List<SimpleAppSpiceUploadResponse.Line> lines,
            Integer released) {
        Map<String, Long> outcomes = lines.stream().collect(Collectors.groupingBy(SimpleAppSpiceUploadResponse.Line::outcome, LinkedHashMap::new,
                Collectors.counting()));
        Map<String, Long> warnings = lines.stream().filter(line -> line.warning() != null)
                .collect(Collectors.groupingBy(SimpleAppSpiceUploadResponse.Line::warning, LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> lookupCounts = lines.stream().filter(line -> line.lookup() != null)
                .collect(Collectors.groupingBy(SimpleAppSpiceUploadResponse.Line::lookup, LinkedHashMap::new, Collectors.counting()));
        List<SimpleAppSpiceUploadResponse.Line> listed = lines.stream()
                .filter(line -> !SimpleAppSpiceLinkConstants.OUTCOME_LINKED.equals(line.outcome())
                        || SpicePatientLookupResult.OFFLINE_SYNC_MATCH.name().equals(line.lookup())).toList();
        return new SimpleAppSpiceUploadResponse(partitionId, null, dryRun, lines.size(), outcomes, warnings, listed, released, lookupCounts);
    }

    private static long count(List<SimpleAppSpiceUploadResponse.Line> lines, String outcome) {
        return lines.stream().filter(line -> outcome.equals(line.outcome())).count();
    }

    private static SimpleAppSpiceUploadResponse.Line line(Decision decision, String outcome, String reason, Long mappingId) {
        return new SimpleAppSpiceUploadResponse.Line(decision.row().lineNumber(), decision.row().spiceLegacyFhirId(), decision.uhisPatientId(),
                outcome, decision.warning(), reason, mappingId);
    }

    private static Row row(PatientLine line) {
        return new Row(line.lineNumber(), line.patientId(), line.spiceLegacyFhirId(), line.fhirResourceType(), line.simpleAppStatus(),
                line.nationalId(), line.outcome(), line.reason());
    }

    private static String clip(String text) {
        if (text == null || text.length() <= SimpleAppSpiceLinkConstants.MAX_STORED_REASON_LENGTH) {
            return text;
        }
        return text.substring(0, SimpleAppSpiceLinkConstants.MAX_STORED_REASON_LENGTH);
    }
}

package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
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

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppAuditConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SpiceLinkConflictException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.ActiveFacility;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.RowSnapshot;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.UhisFacility;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.Validation;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceFacilityServiceImpl.SiteLine;
import com.mdtlabs.coreplatform.adminservice.service.impl.SpiceFacilityResolver.Decision;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger.FacilityRow;
import com.mdtlabs.coreplatform.adminservice.util.SpiceFhirLookup;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Matches one district's SPICE sites to its UHIS health facilities and, unless the upload is a dry run, stores each result
 * in the facility identity map. A match is written CANDIDATE (SimpleApp facility id = the SPICE organisation id) and validated
 * at once. A live Organization is confirmed through fhir-server. Nothing here calls simple-app-service.
 * </p>
 * <p>
 * The facility map is read before anything is decided, in batches of {@code lookup-batch-size} ids per query (not one query
 * per record); the writes stay one per record, because each has its own conflict handling, audit and validation transaction.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Component
public class SpiceFacilityLinkProcessor {

    private static final String IDENTITY_REFUSAL = "the identity rules refused the mapping (CONFLICT)";
    private static final String DUPLICATE_CANDIDATE = "a candidate mapping of this facility to this SimpleApp facility already exists";

    private final SpiceFhirLookup fhir;
    private final SpiceFacilityLinkRepository facilities;
    private final SimpleAppAuditLogger audit;
    private final int lookupBatchSize;
    /** Outcomes after which the facility has an active mapping, so the outbox rows parked on it are released. */
    private static final Set<String> MAPPED = Set.of(SimpleAppSpiceFacilityConstants.OUTCOME_LINKED,
            SimpleAppSpiceFacilityConstants.OUTCOME_ALREADY_LINKED);
    private final SpiceFacilityResolver resolver = new SpiceFacilityResolver();

    public SpiceFacilityLinkProcessor(SpiceFhirLookup fhir, SpiceFacilityLinkRepository facilities, SimpleAppAuditLogger audit,
            @Value(SimpleAppSpiceLinkConstants.PROP_LOOKUP_BATCH_SIZE) int lookupBatchSize) {
        this.fhir = fhir;
        this.facilities = facilities;
        this.audit = audit;
        this.lookupBatchSize = lookupBatchSize;
    }

    /**
     * Matches {@code lines} and returns the upload report. A live upload reports {@code released_rows} as zero: the rows a
     * validation releases are not part of that count.
     */
    public SimpleAppSpiceUploadResponse link(int partitionId, boolean dryRun, String actor, List<SiteLine> lines) {
        List<UhisFacility> ofDistrict = facilities.facilitiesOfDistrict(partitionId);
        Set<String> live = fhir.liveOrganizationIds(ofDistrict.stream().map(UhisFacility::fhirId).toList());
        List<String> liveReferences = ofDistrict.stream().map(UhisFacility::fhirId).filter(Objects::nonNull).filter(live::contains)
                .map(id -> SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX + id).toList();
        Map<String, ActiveFacility> activeByOrganization = facilities.activeByOrganizations(liveReferences, lookupBatchSize);
        Map<String, ActiveFacility> activeBySimpleAppId = facilities.activeBySimpleAppOrLegacy(organizationIds(lines), lookupBatchSize);
        SpiceFacilityResolver.Lookups lookups = new SpiceFacilityResolver.Lookups(ofDistrict, live,
                reference -> Optional.ofNullable(activeByOrganization.get(reference)),
                simpleAppId -> Optional.ofNullable(activeBySimpleAppId.get(simpleAppId)));
        List<SimpleAppSpiceUploadResponse.Line> reported = new ArrayList<>(lines.size());
        List<String> mapped = new ArrayList<>();
        try {
            for (Decision decision : resolver.resolve(lines, lookups)) {
                SimpleAppSpiceUploadResponse.Line line = dryRun ? line(decision, decision.outcome(), decision.reason(), null)
                        : store(partitionId, actor, decision);
                reported.add(line);
                if (!dryRun && MAPPED.contains(line.outcome()) && decision.uhisOrganizationId() != null
                        && !decision.uhisOrganizationId().isBlank()) {
                    mapped.add(SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX + decision.uhisOrganizationId());
                }
            }
        } finally {
            release(mapped);
        }
        Integer released = null;
        if (!dryRun) {
            auditUpload(partitionId, actor, reported);
            released = 0;
        }
        return report(partitionId, dryRun, reported, released);
    }

    /** The trimmed SPICE organisation ids (the SimpleApp facility ids) of the records still to be decided. */
    private static List<String> organizationIds(List<SiteLine> lines) {
        return lines.stream().filter(line -> !SimpleAppSpiceFacilityConstants.OUTCOME_INVALID.equals(line.outcome()))
                .map(SiteLine::spiceOrganizationId).filter(Objects::nonNull).map(String::trim).filter(id -> !id.isEmpty()).toList();
    }

    private SimpleAppSpiceUploadResponse.Line store(int partitionId, String actor, Decision decision) {
        String organizationId = decision.row().spiceOrganizationId() == null ? null : decision.row().spiceOrganizationId().trim();
        String reference = decision.uhisOrganizationId() == null || decision.uhisOrganizationId().isBlank()
                ? null : SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX + decision.uhisOrganizationId();
        if (SimpleAppSpiceFacilityConstants.OUTCOME_LINKED.equals(decision.outcome())) {
            return storeLinked(partitionId, actor, decision, organizationId, reference);
        }
        if (SimpleAppSpiceFacilityConstants.OUTCOME_ALREADY_LINKED.equals(decision.outcome())) {
            facilities.supersedeOpen(partitionId, organizationId);
            return line(decision, decision.outcome(), decision.reason(), null);
        }
        if (SimpleAppSpiceFacilityConstants.STORED_INVALID_OUTCOMES.contains(decision.outcome())) {
            return invalid(partitionId, actor, decision, organizationId, reference, decision.outcome(), decision.reason());
        }
        return line(decision, decision.outcome(), decision.reason(), null);
    }

    private SimpleAppSpiceUploadResponse.Line storeLinked(int partitionId, String actor, Decision decision, String organizationId,
            String reference) {
        long mappingId;
        try {
            Optional<Long> filled = facilities.fillPendingRegistration(partitionId, reference, organizationId, organizationId);
            mappingId = filled.isPresent() ? filled.get()
                    : facilities.saveLine(partitionId, organizationId, reference, organizationId, SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE,
                            null, null);
        } catch (DuplicateKeyException _) {
            return invalid(partitionId, actor, decision, organizationId, reference, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT,
                    DUPLICATE_CANDIDATE);
        }
        audit.facilitySpiceRow(mappingId, SimpleAppAuditConstants.EVENT_REGISTERED, actor, null, FacilityRow.NONE,
                new FacilityRow(SimpleAppSpiceLinkConstants.MAPPING_CANDIDATE, organizationId, organizationId));
        try {
            Validation validation = facilities.validate(mappingId);
            audit.facilitySpiceRow(mappingId, SimpleAppAuditConstants.EVENT_VALIDATED, actor, null, auditRow(validation.before()),
                    new FacilityRow(SimpleAppSpiceLinkConstants.MAPPING_VALIDATED, organizationId, organizationId));
            for (RowSnapshot closed : validation.superseded()) {
                audit.facilitySpiceRow(closed.mappingId(), SimpleAppAuditConstants.EVENT_SUPERSEDED, actor, null, auditRow(closed),
                        auditRow(closed, SimpleAppSpiceLinkConstants.MAPPING_SUPERSEDED));
            }
            return line(decision, SimpleAppSpiceFacilityConstants.OUTCOME_LINKED, decision.reason(), mappingId);
        } catch (SpiceLinkConflictException | DuplicateKeyException _) {
            RowSnapshot before = facilities.markInvalid(mappingId, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT, IDENTITY_REFUSAL);
            audit.facilitySpiceRow(mappingId, SimpleAppAuditConstants.EVENT_INVALIDATED, actor, IDENTITY_REFUSAL, auditRow(before),
                    auditRow(before, SimpleAppSpiceLinkConstants.OUTCOME_INVALID));
            return line(decision, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT, IDENTITY_REFUSAL, mappingId);
        }
    }

    private SimpleAppSpiceUploadResponse.Line invalid(int partitionId, String actor, Decision decision, String organizationId, String reference,
            String errorCode, String reason) {
        long mappingId = facilities.saveLine(partitionId, organizationId, reference, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, errorCode,
                clip(reason));
        audit.facilitySpiceRow(mappingId, SimpleAppAuditConstants.EVENT_INVALIDATED, actor, reason, FacilityRow.NONE,
                new FacilityRow(SimpleAppSpiceLinkConstants.OUTCOME_INVALID, organizationId, null));
        return line(decision, errorCode, reason, mappingId);
    }

    private void auditUpload(int partitionId, String actor, List<SimpleAppSpiceUploadResponse.Line> lines) {
        audit.spiceFacilityLoaded(partitionId, actor, lines.size(),
                count(lines, SimpleAppSpiceFacilityConstants.OUTCOME_LINKED),
                lines.stream().filter(line -> SimpleAppSpiceFacilityConstants.STORED_INVALID_OUTCOMES.contains(line.outcome())).count());
    }

    /**
     * Releases the rows parked on the mapped facilities, {@code lookup-batch-size} facilities per statement, also when the upload
     * failed part-way (those mappings are committed). As before, a failure here is logged and does not fail the upload; a
     * re-upload releases them ({@code ALREADY_LINKED}).
     */
    private void release(List<String> organizationReferences) {
        try {
            facilities.requeueParkedOn(organizationReferences, lookupBatchSize);
        } catch (RuntimeException _) {
            Logger.logError("Facilities were mapped, but releasing their parked rows failed");
        }
    }

    private static SimpleAppSpiceUploadResponse report(int partitionId, boolean dryRun, List<SimpleAppSpiceUploadResponse.Line> lines,
            Integer released) {
        Map<String, Long> outcomes = lines.stream().collect(Collectors.groupingBy(SimpleAppSpiceUploadResponse.Line::outcome, LinkedHashMap::new,
                Collectors.counting()));
        Map<String, Long> warnings = lines.stream().filter(line -> line.warning() != null)
                .collect(Collectors.groupingBy(SimpleAppSpiceUploadResponse.Line::warning, LinkedHashMap::new, Collectors.counting()));
        List<SimpleAppSpiceUploadResponse.Line> listed = lines.stream()
                .filter(line -> !SimpleAppSpiceFacilityConstants.OUTCOME_LINKED.equals(line.outcome())).toList();
        return new SimpleAppSpiceUploadResponse(partitionId, null, dryRun, lines.size(), outcomes, warnings, listed, released, null);
    }

    private static FacilityRow auditRow(RowSnapshot row) {
        return auditRow(row, row.status());
    }

    private static FacilityRow auditRow(RowSnapshot row, String status) {
        return new FacilityRow(status, row.legacyId(), row.simpleAppFacilityId());
    }

    private static long count(List<SimpleAppSpiceUploadResponse.Line> lines, String outcome) {
        return lines.stream().filter(line -> outcome.equals(line.outcome())).count();
    }

    private static SimpleAppSpiceUploadResponse.Line line(Decision decision, String outcome, String reason, Long mappingId) {
        return new SimpleAppSpiceUploadResponse.Line(decision.row().lineNumber(), decision.row().spiceOrganizationId(),
                decision.uhisOrganizationId(), outcome, decision.warning(), reason, mappingId);
    }

    private static String clip(String text) {
        if (text == null || text.length() <= SimpleAppSpiceFacilityConstants.MAX_STORED_REASON_LENGTH) {
            return text;
        }
        return text.substring(0, SimpleAppSpiceFacilityConstants.MAX_STORED_REASON_LENGTH);
    }
}

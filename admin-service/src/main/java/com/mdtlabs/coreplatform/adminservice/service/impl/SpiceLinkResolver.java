package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceLinkRepository.ActiveLink;

/**
 * <p>
 * Decides the outcome of every record of a SPICE patient upload from the Patient search and the identity map. Pure: no I/O
 * of its own, everything it needs is passed in. The key is the SPICE {@code patient_id} (the member's {@code base-entity-id}, or
 * the migration's offline-sync record when no member carries it: such a Patient is passed in like any other and gets no other rules);
 * the national id never makes a link, but it can stop one: when both the record and the matched Patient carry a national id
 * and none agree, a record that would otherwise link becomes {@code NATIONAL_ID_DIFFERS} (stored INVALID, not validated). On
 * the other outcomes a differing national id is only reported as the {@code NATIONAL_ID_DIFFERS} warning.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public class SpiceLinkResolver {

    /** One SPICE patient, as the request check left it. {@code outcome} INVALID means it is only reported. */
    public record Row(int lineNumber, Long patientId, String spiceLegacyFhirId, String fhirResourceType, String simpleAppStatus,
            String nationalId, String outcome, String reason) {
    }

    /** The outcome of one record, before any mapping is written. */
    public record Decision(Row row, String uhisPatientId, String outcome, String warning, String reason) {
    }

    /**
     * Lookups the resolver needs. Patients are keyed by the SPICE patient id and by the UHIS logical id. {@code unmatched} says,
     * for a SPICE patient id without a Patient, what the offline-sync fallback found instead.
     */
    public record Lookups(
            Map<String, Set<String>> patientsByMarker,
            Map<String, Set<String>> nationalIdsByPatient,
            Map<String, SpicePatientLookupResult> unmatched,
            Function<String, Optional<ActiveLink>> activeMappingOfPatient,
            Function<String, Optional<ActiveLink>> activeMappingOfLegacyId) {
    }

    public List<Decision> resolve(List<Row> rows, Lookups lookups) {
        Map<String, Integer> legacyCount = new HashMap<>();
        Map<String, Integer> patientCount = new HashMap<>();
        for (Row row : rows) {
            if (isCandidate(row)) {
                legacyCount.merge(row.spiceLegacyFhirId().trim(), 1, Integer::sum);
                Set<String> matches = lookups.patientsByMarker().getOrDefault(String.valueOf(row.patientId()), Set.of());
                if (matches.size() == 1) {
                    patientCount.merge(matches.iterator().next(), 1, Integer::sum);
                }
            }
        }
        List<Decision> decisions = new ArrayList<>(rows.size());
        for (Row row : rows) {
            decisions.add(decide(row, lookups, legacyCount, patientCount));
        }
        return decisions;
    }

    private Decision decide(Row row, Lookups lookups, Map<String, Integer> legacyCount, Map<String, Integer> patientCount) {
        if (SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(row.outcome())) {
            return new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, null, row.reason());
        }
        if (row.fhirResourceType() == null
                || !SimpleAppSpiceLinkConstants.FHIR_PATIENT.equalsIgnoreCase(row.fhirResourceType().trim())) {
            return new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_NOT_A_PATIENT_ROW, null,
                    "fhir_resource_type is not Patient");
        }
        String legacyId = hasText(row.spiceLegacyFhirId()) ? row.spiceLegacyFhirId().trim() : null;
        if (legacyId == null) {
            return new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, null, "spice_legacy_fhir_id is required");
        }
        String status = hasText(row.simpleAppStatus()) ? row.simpleAppStatus().trim() : "";
        boolean pushFailed = SimpleAppSpiceLinkConstants.SIMPLE_APP_STATUS_FAILURE.equalsIgnoreCase(status);
        if (!pushFailed && !SimpleAppSpiceLinkConstants.SIMPLE_APP_STATUS_SUCCESS.equalsIgnoreCase(status)) {
            return new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, null,
                    "simple_app_status is required: SUCCESS or FAILURE");
        }
        if (legacyCount.getOrDefault(legacyId, 0) > 1) {
            return new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES, null,
                    "the spice_legacy_fhir_id is on " + legacyCount.get(legacyId) + " records");
        }
        Set<String> matches = lookups.patientsByMarker().getOrDefault(String.valueOf(row.patientId()), Set.of());
        if (matches.isEmpty()) {
            SpicePatientLookupResult result = lookups.unmatched().get(String.valueOf(row.patientId()));
            return result == null
                    ? new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT, null,
                            SimpleAppSpiceLinkConstants.REASON_NO_UHIS_PATIENT)
                    : new Decision(row, null, result.outcome(), null, result.reason());
        }
        if (matches.size() > 1) {
            return new Decision(row, null, SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES, null,
                    "the patient_id is on " + matches.size() + " UHIS Patients");
        }
        String patientId = matches.iterator().next();
        if (patientCount.getOrDefault(patientId, 0) > 1) {
            return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES, null,
                    "the UHIS Patient matches " + patientCount.get(patientId) + " records");
        }
        return matched(row, lookups, patientId, legacyId, pushFailed);
    }

    private static Decision matched(Row row, Lookups lookups, String patientId, String legacyId, boolean pushFailed) {
        String warning = nationalIdDiffers(row.nationalId(), lookups.nationalIdsByPatient().getOrDefault(patientId, Set.of()))
                ? SimpleAppSpiceLinkConstants.WARNING_NATIONAL_ID_DIFFERS : null;
        Optional<ActiveLink> active = lookups.activeMappingOfPatient().apply(SimpleAppSpiceLinkConstants.PATIENT_REFERENCE_PREFIX + patientId);
        if (pushFailed) {
            return pushFailedDecision(row, patientId, warning, active);
        }
        if (active.isPresent()) {
            return alreadyMapped(row, patientId, legacyId, warning, active.get());
        }
        Optional<ActiveLink> owner = lookups.activeMappingOfLegacyId().apply(legacyId);
        if (owner.isPresent()) {
            return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, warning,
                    "the spice_legacy_fhir_id is already mapped to another UHIS patient");
        }
        if (warning != null) {
            return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS, warning,
                    "the national_id differs from the UHIS Patient's: the identity is uncertain and is not linked");
        }
        return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_LINKED, null, null);
    }

    private static Decision pushFailedDecision(Row row, String patientId, String warning, Optional<ActiveLink> active) {
        if (active.isPresent()) {
            return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, warning,
                    "the patient already has an active SimpleApp mapping");
        }
        return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_SPICE_PUSH_FAILED, warning,
                "SPICE's push of this patient to SimpleApp failed: it is not sent");
    }

    private static Decision alreadyMapped(Row row, String patientId, String legacyId, String warning, ActiveLink active) {
        if (legacyId.equals(active.simpleAppPatientId())) {
            return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED, warning, null);
        }
        return new Decision(row, patientId, SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT, warning,
                "the patient is already mapped to another SimpleApp id");
    }

    /** Whether a Patient is looked for at all: not for a refused record, nor for one that is no Patient. */
    static boolean isCandidate(Row row) {
        return !SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(row.outcome()) && row.patientId() != null && row.fhirResourceType() != null
                && SimpleAppSpiceLinkConstants.FHIR_PATIENT.equalsIgnoreCase(row.fhirResourceType().trim()) && hasText(row.spiceLegacyFhirId());
    }

    /** True only when both sides have a national id and none of the Patient's equals the supplied one. */
    static boolean nationalIdDiffers(String supplied, Set<String> onPatient) {
        String key = normalize(supplied);
        if (key == null || onPatient.isEmpty()) {
            return false;
        }
        return onPatient.stream().map(SpiceLinkResolver::normalize).noneMatch(key::equals);
    }

    static String normalize(String nationalId) {
        if (nationalId == null) {
            return null;
        }
        String key = nationalId.replaceAll(SimpleAppSpiceLinkConstants.NATIONAL_ID_SEPARATORS, "").toUpperCase(Locale.ROOT);
        return key.isEmpty() ? null : key;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceLinkRepository.ActiveLink;
import com.mdtlabs.coreplatform.adminservice.service.impl.SpiceLinkResolver.Decision;
import com.mdtlabs.coreplatform.adminservice.service.impl.SpiceLinkResolver.Row;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <p>
 * The SPICE patient link rules, with the lookups passed in: one match, none, several, a conflict, a failed push, an existing
 * mapping, and a national id that stops a link when both sides have one and they differ.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
class SpiceLinkResolverTest {

    private final SpiceLinkResolver resolver = new SpiceLinkResolver();
    private final Map<String, Set<String>> byMarker = new HashMap<>(Map.of("43846", Set.of("600")));
    private final Map<String, Set<String>> nationalIds = new HashMap<>(Map.of("600", Set.of("4191964792")));
    private final Map<String, SpicePatientLookupResult> unmatched = new HashMap<>();
    private final Map<String, ActiveLink> activeByPatient = new HashMap<>();
    private final Map<String, ActiveLink> activeByLegacy = new HashMap<>();

    @Test
    void aPushedPatient_links_andAMatchingNationalIdDoesNotWarn() {
        Decision decision = one(row(1, 43846L, "752892", "Patient", "SUCCESS", "419-196-4792"));

        assertThat(decision.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);
        assertThat(decision.uhisPatientId()).isEqualTo("600");
        assertThat(decision.warning()).isNull();
    }

    @Test
    void noPatient_andSeveralPatients() {
        byMarker.clear();
        assertThat(one(row(1, 43846L, "752892", "Patient", "SUCCESS", null)).outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_NO_UHIS_PATIENT);

        byMarker.put("43846", Set.of("600", "601"));
        Decision several = one(row(1, 43846L, "752892", "Patient", "SUCCESS", null));
        assertThat(several.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES);
        assertThat(several.uhisPatientId()).isNull();
    }

    @Test
    void withoutAPatient_theOutcomeAndReasonAreWhatTheFallbackFound() {
        byMarker.clear();
        assertThat(one(row(1, 43846L, "752892", "Patient", "SUCCESS", null)).reason())
                .isEqualTo(SimpleAppSpiceLinkConstants.REASON_NO_UHIS_PATIENT);

        for (SpicePatientLookupResult result : SpicePatientLookupResult.values()) {
            if (result.outcome() != null) {
                unmatched.put("43846", result);
                Decision decision = one(row(1, 43846L, "752892", "Patient", "SUCCESS", null));
                assertThat(decision.outcome()).isEqualTo(result.outcome());
                assertThat(decision.reason()).isEqualTo(result.reason());
                assertThat(decision.uhisPatientId()).isNull();
            }
        }
    }

    @Test
    void onlyAPatientRecordThatWasNotRefused_isLookedFor() {
        assertThat(SpiceLinkResolver.isCandidate(row(1, 43846L, "752892", "Patient", "SUCCESS", null))).isTrue();
        assertThat(SpiceLinkResolver.isCandidate(row(1, 43846L, "752892", "Observation", "SUCCESS", null))).isFalse();
        assertThat(SpiceLinkResolver.isCandidate(row(1, null, "752892", "Patient", "SUCCESS", null))).isFalse();
        assertThat(SpiceLinkResolver.isCandidate(new Row(1, 43846L, "752892", "Patient", "SUCCESS", null,
                SimpleAppSpiceLinkConstants.OUTCOME_INVALID, "bad"))).isFalse();
    }

    @Test
    void aFailedPush_andAFailedPushOfAnAlreadyMappedPatient() {
        assertThat(one(row(1, 43846L, "752892", "Patient", "FAILURE", null)).outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_SPICE_PUSH_FAILED);

        activeByPatient.put("Patient/600", new ActiveLink("Patient/600", "752892"));
        assertThat(one(row(1, 43846L, "752892", "Patient", "FAILURE", null)).outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
    }

    @Test
    void anActiveMappingOfTheSameSimpleAppId_isAlreadyLinked_andAnotherIdConflicts() {
        activeByPatient.put("Patient/600", new ActiveLink("Patient/600", "752892"));
        assertThat(one(row(1, 43846L, "752892", "Patient", "SUCCESS", null)).outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED);

        activeByPatient.put("Patient/600", new ActiveLink("Patient/600", "other"));
        assertThat(one(row(1, 43846L, "752892", "Patient", "SUCCESS", null)).outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
    }

    @Test
    void aLegacyIdOwnedBySomeoneElse_conflicts() {
        activeByLegacy.put("752892", new ActiveLink("Patient/1", "752892"));
        Decision owned = one(row(1, 43846L, "752892", "Patient", "SUCCESS", null));
        assertThat(owned.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_CONFLICT);
    }

    @Test
    void aDifferentNationalIdOnBothSides_isNotLinked() {
        nationalIds.put("600", Set.of("111"));
        Decision differs = one(row(1, 43846L, "752892", "Patient", "SUCCESS", "4191964792"));

        assertThat(differs.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_NATIONAL_ID_DIFFERS);
        assertThat(differs.uhisPatientId()).isEqualTo("600");
        assertThat(differs.warning()).isEqualTo(SimpleAppSpiceLinkConstants.WARNING_NATIONAL_ID_DIFFERS);
        assertThat(differs.reason()).isNotBlank();
        assertThat(differs.outcome()).isIn(SimpleAppSpiceLinkConstants.STORED_INVALID_OUTCOMES);
    }

    @Test
    void aNationalIdMissingOnEitherSide_stillLinks() {
        assertThat(one(row(1, 43846L, "752892", "Patient", "SUCCESS", null)).outcome())
                .isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);

        nationalIds.clear();
        Decision noneOnPatient = one(row(1, 43846L, "752892", "Patient", "SUCCESS", "4191964792"));
        assertThat(noneOnPatient.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_LINKED);
        assertThat(noneOnPatient.warning()).isNull();
    }

    @Test
    void aDifferentNationalIdOnAnAlreadyLinkedPatient_onlyWarns() {
        nationalIds.put("600", Set.of("111"));
        activeByPatient.put("Patient/600", new ActiveLink("Patient/600", "752892"));
        Decision already = one(row(1, 43846L, "752892", "Patient", "SUCCESS", "4191964792"));

        assertThat(already.outcome()).isEqualTo(SimpleAppSpiceLinkConstants.OUTCOME_ALREADY_LINKED);
        assertThat(already.warning()).isEqualTo(SimpleAppSpiceLinkConstants.WARNING_NATIONAL_ID_DIFFERS);
    }

    @Test
    void theSameLegacyIdOnTwoRecords_isMultipleMatches_andARefusedRecordIsOnlyReported() {
        List<Decision> decisions = resolver.resolve(List.of(row(1, 43846L, "752892", "Patient", "SUCCESS", null),
                row(2, 43847L, "752892", "Patient", "SUCCESS", null)), lookups());

        assertThat(decisions).extracting(Decision::outcome).containsOnly(SimpleAppSpiceLinkConstants.OUTCOME_MULTIPLE_MATCHES);

        Row invalid = new Row(1, null, null, null, null, null, SimpleAppSpiceLinkConstants.OUTCOME_INVALID, "not an object");
        assertThat(resolver.resolve(List.of(invalid), lookups()).get(0).reason()).isEqualTo("not an object");
    }

    @Test
    void nationalIdsDifferOnlyWhenBothSidesHaveOne() {
        assertThat(SpiceLinkResolver.nationalIdDiffers(null, Set.of("1"))).isFalse();
        assertThat(SpiceLinkResolver.nationalIdDiffers("1", Set.of())).isFalse();
        assertThat(SpiceLinkResolver.nationalIdDiffers("1", Set.of("2"))).isTrue();
        assertThat(SpiceLinkResolver.normalize(" - ")).isNull();
        assertThat(Instant.EPOCH).isNotNull();
    }

    private Decision one(Row row) {
        return resolver.resolve(List.of(row), lookups()).get(0);
    }

    private SpiceLinkResolver.Lookups lookups() {
        return new SpiceLinkResolver.Lookups(byMarker, nationalIds, unmatched, reference -> Optional.ofNullable(activeByPatient.get(reference)),
                legacy -> Optional.ofNullable(activeByLegacy.get(legacy)));
    }

    private static Row row(int line, Long patientId, String legacy, String type, String status, String nationalId) {
        return new Row(line, patientId, legacy, type, status, nationalId, null, null);
    }
}

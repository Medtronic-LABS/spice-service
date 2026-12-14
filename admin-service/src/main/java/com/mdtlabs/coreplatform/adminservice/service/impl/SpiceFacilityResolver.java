package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.ActiveFacility;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.UhisFacility;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceFacilityServiceImpl.SiteLine;

/**
 * <p>
 * Decides the outcome of every SPICE site of an upload. A site matches the UHIS health facility of the upload's district
 * whose name is equal after the migration's normalisation. Exactly one match is required. The SimpleApp facility id is the
 * SPICE organisation id. {@code simple_app_status} never decides a match: FAILURE only adds a warning.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public class SpiceFacilityResolver {

    /** The outcome of one record, before any mapping is written. */
    public record Decision(SiteLine row, UhisFacility facility, String outcome, String warning, String reason) {

        public String uhisOrganizationId() {
            return facility == null ? null : facility.fhirId();
        }
    }

    /**
     * @param facilitiesOfDistrict the active UHIS facilities of the upload's district only
     * @param liveOrganizations    the logical ids of those facilities' Organizations that fhir-server still serves
     */
    public record Lookups(
            List<UhisFacility> facilitiesOfDistrict,
            Set<String> liveOrganizations,
            Function<String, Optional<ActiveFacility>> activeMappingOfOrganization,
            Function<String, Optional<ActiveFacility>> activeMappingOfSimpleAppId) {
    }

    public List<Decision> resolve(List<SiteLine> rows, Lookups lookups) {
        Map<String, List<UhisFacility>> byName = lookups.facilitiesOfDistrict().stream()
                .collect(Collectors.groupingBy(facility -> normalize(facility.name())));
        Map<String, Integer> organizationIdCount = new HashMap<>();
        Map<Long, Integer> facilityCount = new HashMap<>();
        for (SiteLine row : rows) {
            if (isComplete(row)) {
                organizationIdCount.merge(row.spiceOrganizationId().trim(), 1, Integer::sum);
                List<UhisFacility> matches = byName.getOrDefault(normalize(row.spiceSiteName()), List.of());
                if (matches.size() == 1) {
                    facilityCount.merge(matches.get(0).id(), 1, Integer::sum);
                }
            }
        }
        List<Decision> decisions = new ArrayList<>(rows.size());
        for (SiteLine row : rows) {
            decisions.add(decide(row, lookups, byName, organizationIdCount, facilityCount));
        }
        return decisions;
    }

    private Decision decide(SiteLine row, Lookups lookups, Map<String, List<UhisFacility>> byName, Map<String, Integer> organizationIdCount,
            Map<Long, Integer> facilityCount) {
        if (SimpleAppSpiceFacilityConstants.OUTCOME_INVALID.equals(row.outcome())) {
            return new Decision(row, null, SimpleAppSpiceFacilityConstants.OUTCOME_INVALID, null, row.reason());
        }
        if (!isComplete(row)) {
            return new Decision(row, null, SimpleAppSpiceFacilityConstants.OUTCOME_INVALID, null,
                    "spice_site_id, spice_site_name, spice_organization_id and simple_app_status are required");
        }
        String warning = SimpleAppSpiceFacilityConstants.SIMPLE_APP_STATUS_FAILURE.equalsIgnoreCase(row.simpleAppStatus().trim())
                ? SimpleAppSpiceFacilityConstants.WARNING_SPICE_SITE_STATUS_FAILURE : null;
        String simpleAppId = row.spiceOrganizationId().trim();
        if (organizationIdCount.getOrDefault(simpleAppId, 0) > 1) {
            return new Decision(row, null, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT, warning,
                    "the spice_organization_id is on " + organizationIdCount.get(simpleAppId) + " records");
        }
        List<UhisFacility> matches = byName.getOrDefault(normalize(row.spiceSiteName()), List.of());
        if (matches.isEmpty()) {
            return new Decision(row, null, SimpleAppSpiceFacilityConstants.OUTCOME_NO_MATCH, warning,
                    "no UHIS health facility of the district has this name");
        }
        if (matches.size() > 1) {
            return new Decision(row, null, SimpleAppSpiceFacilityConstants.OUTCOME_MULTIPLE_MATCHES, warning,
                    matches.size() + " UHIS health facilities of the district have this name");
        }
        UhisFacility facility = matches.get(0);
        if (facilityCount.getOrDefault(facility.id(), 0) > 1) {
            return new Decision(row, facility, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT, warning,
                    "the UHIS facility is matched by " + facilityCount.get(facility.id()) + " SPICE sites");
        }
        if (facility.fhirId() == null || facility.fhirId().isBlank() || !lookups.liveOrganizations().contains(facility.fhirId())) {
            return new Decision(row, facility, SimpleAppSpiceFacilityConstants.OUTCOME_NO_UHIS_ORGANIZATION, warning,
                    "the matched UHIS facility has no live FHIR Organization");
        }
        Optional<ActiveFacility> active = lookups.activeMappingOfOrganization()
                .apply(SimpleAppSpiceFacilityConstants.ORGANIZATION_REFERENCE_PREFIX + facility.fhirId());
        if (active.isPresent()) {
            return simpleAppId.equals(active.get().simpleAppFacilityId())
                    ? new Decision(row, facility, SimpleAppSpiceFacilityConstants.OUTCOME_ALREADY_LINKED, warning, null)
                    : new Decision(row, facility, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT, warning,
                            "the UHIS facility is already mapped to another SimpleApp facility");
        }
        if (lookups.activeMappingOfSimpleAppId().apply(simpleAppId).isPresent()) {
            return new Decision(row, facility, SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT, warning,
                    "the spice_organization_id is already mapped to another UHIS facility");
        }
        return new Decision(row, facility, SimpleAppSpiceFacilityConstants.OUTCOME_LINKED, warning, null);
    }

    private static boolean isComplete(SiteLine row) {
        return !SimpleAppSpiceFacilityConstants.OUTCOME_INVALID.equals(row.outcome()) && row.spiceSiteId() != null
                && hasText(row.spiceSiteName()) && hasText(row.spiceOrganizationId()) && hasText(row.simpleAppStatus());
    }

    /**
     * The migration's facility-name normalisation: lower case, brackets, hyphens, underscores, slashes, dots and commas
     * become spaces, spaces are collapsed and the word "upazila" is dropped.
     */
    public static String normalize(String name) {
        if (name == null) {
            return "";
        }
        String text = name.trim().toLowerCase(Locale.ROOT).replaceAll(SimpleAppSpiceFacilityConstants.NAME_SEPARATORS, " ")
                .replaceAll("\\s+", " ").trim();
        return Arrays.stream(text.split(" ")).filter(word -> !word.isEmpty() && !SimpleAppSpiceFacilityConstants.IGNORED_NAME_WORD.equals(word))
                .collect(Collectors.joining(" "));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
